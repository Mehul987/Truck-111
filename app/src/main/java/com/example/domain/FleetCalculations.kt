package com.example.domain

import com.example.model.AccountEntry
import com.example.model.AttendanceRecord
import com.example.model.BankAccount
import com.example.model.ComplianceDocument
import com.example.model.Customer
import com.example.model.Driver
import com.example.model.DriverLedgerEntry
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Payment
import com.example.model.Supplier
import com.example.model.Trip
import com.example.model.Truck
import kotlin.math.max
import kotlin.math.roundToLong

data class TripFinancialSummary(
  val baseFreightPaise: Long,
  val extraChargesPaise: Long,
  val totalFreightPaise: Long,
  val commissionPaise: Long,
  val approvedFuelPaise: Long,
  val approvedOtherExpensePaise: Long,
  val totalTripExpensesPaise: Long,
  val cashProfitPaise: Long,
  val allocatedFixedCostPaise: Long,
  val netProfitPaise: Long,
  val receivedAllocatedPaise: Long,
  val tdsDeductedPaise: Long,
  val balanceDuePaise: Long,
  val kmRun: Long,
  val profitPerKmPaise: Long,
  val driverWalletSpentPaise: Long,
  val driverWalletBalancePaise: Long
)

data class CustomerAgeingSummary(
  val customerId: String,
  val totalOutstandingPaise: Long,
  val bucket0to30Paise: Long,
  val bucket31to60Paise: Long,
  val bucket61to90Paise: Long,
  val bucket90PlusPaise: Long,
  val overduePaise: Long
)

data class FastagParsedRow(
  val txnId: String,
  val vehicleRegNo: String,
  val txnDate: String,
  val plaza: String,
  val amountPaise: Long,
  val matchedTruckId: String?,
  val matchedTripId: String?,
  val isDuplicate: Boolean
)

object FleetCalculations {

  fun calculateFreightAmountPaise(freightType: String, ratePaise: Long, qty: Double): Long {
    return when (freightType.uppercase()) {
      "PER_MT", "PER_KM" -> (ratePaise * qty).roundToLong()
      else -> ratePaise
    }
  }

  /**
   * Part 9.1: Total freight = Freight amount + extra charges - shortage - damage + detention
   */
  fun calculateTotalTripFreightPaise(trip: Trip): Long {
    val extras = trip.loadingChargePaise + trip.unloadingChargePaise +
      trip.detentionChargePaise + trip.otherChargePaise
    return (trip.freightAmountPaise + extras - trip.shortagePaise - trip.damagePaise)
      .coerceAtLeast(0L)
  }

  fun calculateCommissionPaise(trip: Trip): Long {
    if (trip.commissionValue <= 0.0) return 0L
    return if (trip.commissionType.uppercase() == "PERCENT") {
      (trip.freightAmountPaise * (trip.commissionValue / 100.0)).roundToLong()
    } else {
      (trip.commissionValue * 100.0).roundToLong()
    }
  }

  /**
   * Part 9.1:
   * Allocated fixed cost = (Monthly EMI + insurance/12 + permit and tax/12 + driver fixed salary)
   *                        / days in month * trip days
   */
  fun calculateAllocatedFixedCostPaise(
    monthlyEmiPaise: Long,
    annualInsurancePaise: Long = 0L,
    annualPermitTaxPaise: Long = 0L,
    driverMonthlyFixedSalaryPaise: Long = 0L,
    tripDays: Int = 1,
    daysInMonth: Int = 30
  ): Long {
    val monthlyFixed = monthlyEmiPaise + (annualInsurancePaise / 12L) +
      (annualPermitTaxPaise / 12L) + driverMonthlyFixedSalaryPaise
    if (monthlyFixed <= 0L || daysInMonth <= 0) return 0L
    val safeDays = max(1, tripDays)
    return ((monthlyFixed.toDouble() / daysInMonth.toDouble()) * safeDays).roundToLong()
  }

  fun summarizeTrip(
    trip: Trip,
    truck: Truck?,
    driver: Driver?,
    fuelEntries: List<FuelEntry>,
    expenses: List<Expense>,
    payments: List<Payment>,
    documents: List<ComplianceDocument> = emptyList(),
    commissionAsDeduction: Boolean = false
  ): TripFinancialSummary {
    val extras = trip.loadingChargePaise + trip.unloadingChargePaise +
      trip.detentionChargePaise + trip.otherChargePaise
    val totalFreight = calculateTotalTripFreightPaise(trip)
    val commissionPaise = calculateCommissionPaise(trip)

    val approvedFuel = fuelEntries
      .filter { !it.archived && it.tripId == trip.id && it.approvalStatus == "APPROVED" }
      .sumOf { it.amountPaise }

    val approvedTripExpenses = expenses
      .filter { !it.archived && it.tripId == trip.id && it.approvalStatus == "APPROVED" }
      .sumOf { it.amountPaise }

    val totalExpenses = approvedFuel + approvedTripExpenses +
      if (!commissionAsDeduction) commissionPaise else 0L

    val effectiveFreight = if (commissionAsDeduction) totalFreight - commissionPaise else totalFreight
    val cashProfit = effectiveFreight - totalExpenses

    val startMs = IndianFormatting.parseDateToMillis(trip.startDate)
    val endMs = when {
      trip.deliveredAtMillis > 0L -> trip.deliveredAtMillis
      trip.closedAtMillis > 0L -> trip.closedAtMillis
      else -> IndianFormatting.parseDateToMillis(trip.expectedDeliveryDate) ?: System.currentTimeMillis()
    }
    val tripDays = if (startMs != null) {
      max(1, ((endMs - startMs) / (1000L * 60L * 60L * 24L)).toInt() + 1)
    } else 1

    val truckDocs = documents.filter { !it.archived && it.ownerType == "TRUCK" && it.ownerRefId == trip.truckId }
    val insuranceAnnual = truckDocs
      .filter { it.docType.contains("Insurance", ignoreCase = true) }
      .sumOf { it.renewalCostPaise }
    val permitTaxAnnual = truckDocs
      .filter {
        it.docType.contains("Permit", ignoreCase = true) ||
          it.docType.contains("Tax", ignoreCase = true)
      }
      .sumOf { it.renewalCostPaise }

    val fixedSalary = if (driver?.payType == "MONTHLY") driver.payRatePaise else 0L
    val monthKey = if (trip.startDate.length >= 10) {
      val ms = IndianFormatting.parseDateToMillis(trip.startDate)
      if (ms != null) IndianFormatting.currentMonthKey(ms) else IndianFormatting.currentMonthKey()
    } else IndianFormatting.currentMonthKey()

    val allocatedFixedCost = calculateAllocatedFixedCostPaise(
      monthlyEmiPaise = truck?.emiAmountPaise ?: 0L,
      annualInsurancePaise = insuranceAnnual,
      annualPermitTaxPaise = permitTaxAnnual,
      driverMonthlyFixedSalaryPaise = fixedSalary,
      tripDays = tripDays,
      daysInMonth = IndianFormatting.daysInMonth(monthKey)
    )

    val netProfit = cashProfit - allocatedFixedCost

    // Allocations from payments + inline customer advance if not already represented by a payment allocation
    val allocatedFromPayments = payments
      .filter { !it.archived && it.direction == "IN" && it.chequeStatus != "BOUNCED" }
      .sumOf { payment ->
        payment.allocations
          .filter { it.targetType == "TRIP" && it.targetId == trip.id }
          .sumOf { it.amountPaise }
      }
    val received = if (allocatedFromPayments > 0L) allocatedFromPayments else trip.customerAdvancePaise
    val tdsPaise = if (trip.tdsPercent > 0.0) {
      (totalFreight * (trip.tdsPercent / 100.0)).roundToLong()
    } else 0L

    val balanceDue = (totalFreight - received - tdsPaise).coerceAtLeast(0L)

    val kmRun = when {
      trip.endOdometer > trip.startOdometer -> trip.endOdometer - trip.startOdometer
      trip.distanceKm > 0L -> trip.distanceKm
      else -> 0L
    }
    val profitPerKm = if (kmRun > 0L) cashProfit / kmRun else 0L

    val driverFuelPaid = fuelEntries
      .filter {
        !it.archived && it.tripId == trip.id && it.approvalStatus == "APPROVED" &&
          it.paidBy.contains("Driver", ignoreCase = true)
      }
      .sumOf { it.amountPaise }
    val driverExpPaid = expenses
      .filter {
        !it.archived && it.tripId == trip.id && it.approvalStatus == "APPROVED" &&
          it.paidBy.contains("Driver", ignoreCase = true)
      }
      .sumOf { it.amountPaise }
    val driverSpent = driverFuelPaid + driverExpPaid
    val driverWalletBalance = trip.driverCashGivenPaise - driverSpent

    return TripFinancialSummary(
      baseFreightPaise = trip.freightAmountPaise,
      extraChargesPaise = extras,
      totalFreightPaise = totalFreight,
      commissionPaise = commissionPaise,
      approvedFuelPaise = approvedFuel,
      approvedOtherExpensePaise = approvedTripExpenses,
      totalTripExpensesPaise = totalExpenses,
      cashProfitPaise = cashProfit,
      allocatedFixedCostPaise = allocatedFixedCost,
      netProfitPaise = netProfit,
      receivedAllocatedPaise = received,
      tdsDeductedPaise = tdsPaise,
      balanceDuePaise = balanceDue,
      kmRun = kmRun,
      profitPerKmPaise = profitPerKm,
      driverWalletSpentPaise = driverSpent,
      driverWalletBalancePaise = driverWalletBalance
    )
  }

  /**
   * Part 9.1: Diesel mileage (km/l) between two consecutive full-tank fills:
   * (odometer now - odometer at last full fill) / litres filled since the last full fill, including partial fills.
   */
  fun calculateTruckMileageKmPerL(entries: List<FuelEntry>): Double {
    val approved = entries
      .filter { !it.archived && it.approvalStatus == "APPROVED" && it.odometer > 0L && it.litres > 0.0 }
      .sortedBy { it.odometer }

    var lastFullOdometer: Long? = null
    var accumulatedLitres = 0.0
    var totalKm = 0L
    var totalLitresBetweenFulls = 0.0

    for (entry in approved) {
      if (lastFullOdometer == null) {
        if (entry.fullTank) {
          lastFullOdometer = entry.odometer
          accumulatedLitres = 0.0
        }
      } else {
        accumulatedLitres += entry.litres
        if (entry.fullTank && entry.odometer > lastFullOdometer && accumulatedLitres > 0.0) {
          totalKm += (entry.odometer - lastFullOdometer)
          totalLitresBetweenFulls += accumulatedLitres
          lastFullOdometer = entry.odometer
          accumulatedLitres = 0.0
        }
      }
    }

    return if (totalLitresBetweenFulls > 0.0) {
      totalKm.toDouble() / totalLitresBetweenFulls
    } else 0.0
  }

  fun calculatePerFillMileages(entries: List<FuelEntry>): Map<String, Double> {
    val approved = entries
      .filter { !it.archived && it.approvalStatus == "APPROVED" && it.odometer > 0L && it.litres > 0.0 }
      .sortedBy { it.odometer }
    val result = mutableMapOf<String, Double>()
    var lastFullOdometer: Long? = null
    var accumulatedLitres = 0.0
    for (entry in approved) {
      if (lastFullOdometer == null) {
        if (entry.fullTank) {
          lastFullOdometer = entry.odometer
          accumulatedLitres = 0.0
        }
      } else {
        accumulatedLitres += entry.litres
        if (entry.fullTank && entry.odometer > lastFullOdometer && accumulatedLitres > 0.0) {
          result[entry.id] = (entry.odometer - lastFullOdometer).toDouble() / accumulatedLitres
          lastFullOdometer = entry.odometer
          accumulatedLitres = 0.0
        }
      }
    }
    return result
  }

  /**
   * Part 9.1:
   * Customer outstanding = Opening balance + sum(freight billed) - sum(payment allocations) - sum(deductions) - unallocated advance
   */
  fun calculateCustomerOutstandingPaise(
    customer: Customer,
    trips: List<Trip>,
    payments: List<Payment>
  ): Long {
    val opening = if (customer.openingBalanceOwedByCustomer) {
      customer.openingBalancePaise
    } else {
      -customer.openingBalancePaise
    }
    val customerTrips = trips.filter { !it.archived && it.customerId == customer.id && it.status != "CANCELLED" && it.status != "DRAFT" }
    val freightBilled = customerTrips.sumOf { calculateTotalTripFreightPaise(it) }

    val customerPayments = payments.filter {
      !it.archived && it.direction == "IN" && it.partyType == "CUSTOMER" &&
        it.partyId == customer.id && it.chequeStatus != "BOUNCED"
    }
    val totalPaid = customerPayments.sumOf { it.amountPaise + it.tdsPaise + it.otherDeductionPaise }

    // Also include inline customerAdvancePaise for trips that do NOT have a linked payment allocation
    val allocatedByTripId = customerPayments
      .flatMap { it.allocations }
      .filter { it.targetType == "TRIP" }
      .groupBy { it.targetId }
      .mapValues { (_, list) -> list.sumOf { it.amountPaise } }

    val inlineAdvancesNotInPayments = customerTrips.sumOf { trip ->
      val fromPayments = allocatedByTripId[trip.id] ?: 0L
      if (fromPayments == 0L) trip.customerAdvancePaise else 0L
    }

    return opening + freightBilled - totalPaid - inlineAdvancesNotInPayments
  }

  fun calculateCustomerAgeing(
    customer: Customer,
    trips: List<Trip>,
    payments: List<Payment>,
    todayDate: String = IndianFormatting.todayDateString()
  ): CustomerAgeingSummary {
    val customerTrips = trips.filter {
      !it.archived && it.customerId == customer.id && it.status != "CANCELLED" && it.status != "DRAFT"
    }
    val customerPayments = payments.filter {
      !it.archived && it.direction == "IN" && it.partyType == "CUSTOMER" &&
        it.partyId == customer.id && it.chequeStatus != "BOUNCED"
    }

    var b0to30 = 0L
    var b31to60 = 0L
    var b61to90 = 0L
    var b90Plus = 0L
    var overdue = 0L

    for (trip in customerTrips) {
      val totalFreight = calculateTotalTripFreightPaise(trip)
      val allocated = customerPayments
        .flatMap { it.allocations }
        .filter { it.targetType == "TRIP" && it.targetId == trip.id }
        .sumOf { it.amountPaise }
      val received = if (allocated > 0L) allocated else trip.customerAdvancePaise
      val due = (totalFreight - received).coerceAtLeast(0L)
      if (due <= 0L) continue

      val ageDays = IndianFormatting.daysBetween(trip.startDate, todayDate).coerceAtLeast(0)
      when {
        ageDays <= 30 -> b0to30 += due
        ageDays <= 60 -> b31to60 += due
        ageDays <= 90 -> b61to90 += due
        else -> b90Plus += due
      }
      if (ageDays > customer.creditDays) {
        overdue += due
      }
    }

    val totalOutstanding = calculateCustomerOutstandingPaise(customer, trips, payments)
    return CustomerAgeingSummary(
      customerId = customer.id,
      totalOutstandingPaise = totalOutstanding,
      bucket0to30Paise = b0to30,
      bucket31to60Paise = b31to60,
      bucket61to90Paise = b61to90,
      bucket90PlusPaise = b90Plus,
      overduePaise = overdue
    )
  }

  fun calculateSupplierPayablePaise(
    supplier: Supplier,
    fuelEntries: List<FuelEntry>,
    expenses: List<Expense>,
    payments: List<Payment>
  ): Long {
    val fuelCredit = fuelEntries
      .filter {
        !it.archived && it.supplierId == supplier.id && it.approvalStatus == "APPROVED" &&
          it.paymentMode.contains("Credit", ignoreCase = true)
      }
      .sumOf { it.amountPaise }
    val expCredit = expenses
      .filter {
        !it.archived && it.supplierId == supplier.id && it.approvalStatus == "APPROVED" &&
          (it.paymentMode.contains("Credit", ignoreCase = true) ||
            it.paidBy.contains("Credit", ignoreCase = true))
      }
      .sumOf { it.amountPaise }
    val paid = payments
      .filter {
        !it.archived && it.direction == "OUT" && it.partyId == supplier.id &&
          it.chequeStatus != "BOUNCED"
      }
      .sumOf { it.amountPaise + it.otherDeductionPaise }

    return supplier.openingBalancePaise + fuelCredit + expCredit - paid
  }

  /**
   * Part 9.1: Driver advance balance = Opening advance + advances given - recoveries
   */
  fun calculateDriverAdvanceBalancePaise(driver: Driver, ledgerEntries: List<DriverLedgerEntry>): Long {
    val entries = ledgerEntries.filter { !it.archived && it.driverId == driver.id }
    val given = entries
      .filter { it.entryType == "ADVANCE" || it.entryType == "FINE" }
      .sumOf { it.amountPaise }
    val recovered = entries
      .filter { it.entryType == "RECOVERY" }
      .sumOf { it.amountPaise }
    return (driver.openingAdvancePaise + given - recovered).coerceAtLeast(0L)
  }

  /**
   * Part 9.1: Salary payable = (Pay rate * payable days or trips or km) + batta + bonus - deductions - advance recovery
   */
  fun calculateSalaryPayablePaise(
    driver: Driver,
    tripsInMonth: List<Trip>,
    attendanceInMonth: List<AttendanceRecord>,
    bonusPaise: Long = 0L,
    deductionsPaise: Long = 0L,
    advanceRecoveryPaise: Long = 0L
  ): Long {
    val driverTrips = tripsInMonth.filter {
      !it.archived && it.driverId == driver.id && it.status != "CANCELLED"
    }
    val presentDays = attendanceInMonth
      .filter { !it.archived && it.personId == driver.id }
      .sumOf {
        when (it.status) {
          "PRESENT", "ON_TRIP" -> 1.0
          "HALF" -> 0.5
          else -> 0.0
        }
      }

    val basePay = when (driver.payType) {
      "MONTHLY" -> driver.payRatePaise
      "DAILY" -> (driver.payRatePaise * presentDays).roundToLong()
      "PER_TRIP" -> driver.payRatePaise * driverTrips.size
      "PER_KM" -> {
        val km = driverTrips.sumOf {
          if (it.endOdometer > it.startOdometer) it.endOdometer - it.startOdometer else it.distanceKm
        }
        driver.payRatePaise * km
      }
      else -> driver.payRatePaise
    }

    val battaDays = if (presentDays > 0.0) presentDays else driverTrips.size.toDouble()
    val battaEarned = (driver.battaPerDayPaise * battaDays).roundToLong()
    return basePay + battaEarned + bonusPaise - deductionsPaise - advanceRecoveryPaise
  }

  /**
   * Part 4 / S-33: Score (0-100) from mileage (40%), on-time (20%), shortage-free (20%), docs (10%), attendance (10%)
   */
  fun calculateDriverPerformanceScore(
    mileageRatio: Double = 1.0,
    onTimeRatio: Double = 1.0,
    shortageFreeRatio: Double = 1.0,
    docDisciplineRatio: Double = 1.0,
    attendanceRatio: Double = 1.0
  ): Int {
    val score = (mileageRatio.coerceIn(0.0, 1.0) * 40.0) +
      (onTimeRatio.coerceIn(0.0, 1.0) * 20.0) +
      (shortageFreeRatio.coerceIn(0.0, 1.0) * 20.0) +
      (docDisciplineRatio.coerceIn(0.0, 1.0) * 10.0) +
      (attendanceRatio.coerceIn(0.0, 1.0) * 10.0)
    return score.toInt().coerceIn(0, 100)
  }

  fun calculateAccountBalancePaise(account: BankAccount, entries: List<AccountEntry>): Long {
    val accEntries = entries.filter { !it.archived && it.accountId == account.id }
    val totalIn = accEntries.filter { it.direction == "IN" }.sumOf { it.amountPaise }
    val totalOut = accEntries.filter { it.direction == "OUT" }.sumOf { it.amountPaise }
    return account.openingBalancePaise + totalIn - totalOut
  }

  /**
   * S-65: FASTag CSV import parser: txnId,vehicleNo,date(dd-MM-yyyy),plaza,amountRupees
   */
  fun parseFastagCsv(
    csvText: String,
    trucks: List<Truck>,
    trips: List<Trip>,
    existingExpenses: List<Expense>
  ): List<FastagParsedRow> {
    val existingTxnIds = existingExpenses.mapNotNull { it.fastagTxnId.takeIf { id -> id.isNotBlank() } }.toSet()
    val rows = mutableListOf<FastagParsedRow>()

    csvText.lineSequence()
      .map { it.trim() }
      .filter { it.isNotBlank() && !it.startsWith("txn", ignoreCase = true) && !it.startsWith("#") }
      .forEachIndexed { idx, line ->
        val cols = line.split(",").map { it.trim() }
        if (cols.size >= 4) {
          val txnId = cols[0].ifBlank { "FTG-${System.currentTimeMillis()}-$idx" }
          val reg = cols[1].uppercase().replace(" ", "").replace("-", "")
          val date = cols[2]
          val plaza = if (cols.size >= 5) cols[3] else "Highway Toll Plaza"
          val amountStr = if (cols.size >= 5) cols[4] else cols[3]
          val amountPaise = IndianFormatting.rupeesToPaise(amountStr)

          val matchedTruck = trucks.firstOrNull {
            !it.archived && it.regNo.uppercase().replace(" ", "").replace("-", "") == reg
          }
          val matchedTrip = if (matchedTruck != null) {
            trips.firstOrNull {
              !it.archived && it.truckId == matchedTruck.id &&
                (it.status == "RUNNING" || it.status == "DELIVERED" || it.startDate == date)
            }
          } else null

          rows.add(
            FastagParsedRow(
              txnId = txnId,
              vehicleRegNo = cols[1].uppercase(),
              txnDate = date,
              plaza = plaza,
              amountPaise = amountPaise,
              matchedTruckId = matchedTruck?.id,
              matchedTripId = matchedTrip?.id,
              isDuplicate = txnId in existingTxnIds
            )
          )
        }
      }
    return rows
  }
}
