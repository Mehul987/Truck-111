package com.example

import com.example.domain.FleetCalculations
import com.example.domain.IndianFormatting
import com.example.model.AttendanceRecord
import com.example.model.Customer
import com.example.model.Driver
import com.example.model.DriverLedgerEntry
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Payment
import com.example.model.PaymentAllocation
import com.example.model.Trip
import com.example.model.Truck
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FleetCalculationsTest {

  @Test
  fun patelRoadlinesPart7ExampleCalculatesExactProfitAndBalance() {
    val truck = Truck(
      id = "trk_1",
      regNo = "GJ36AB4521",
      emiAmountPaise = 0L,
      benchmarkMileage = 4.0
    )
    val driver = Driver(
      id = "drv_1",
      name = "Ramesh",
      payType = "PER_TRIP",
      payRatePaise = 2_000_00L
    )
    val trip = Trip(
      id = "trip_1",
      tripNo = "T-2026-0001",
      customerId = "cust_1",
      truckId = truck.id,
      driverId = driver.id,
      fromPlace = "Morbi",
      toPlace = "Delhi",
      material = "Tiles",
      weightMt = 18.0,
      freightType = "FIXED",
      freightRatePaise = 42_000_00L,
      freightAmountPaise = 42_000_00L,
      detentionChargePaise = 1_000_00L,
      damagePaise = 600_00L,
      customerAdvancePaise = 10_000_00L,
      driverCashGivenPaise = 5_000_00L,
      startOdometer = 120_000L,
      endOdometer = 121_120L,
      status = "CLOSED"
    )
    val fuels = listOf(
      FuelEntry(
        id = "f1",
        truckId = truck.id,
        tripId = trip.id,
        litres = 220.0,
        ratePaise = 93_18L,
        amountPaise = 20_500_00L,
        odometer = 120_450L,
        fullTank = true,
        approvalStatus = "APPROVED"
      )
    )
    val expenses = listOf(
      Expense(id = "e1", tripId = trip.id, truckId = truck.id, category = "Toll / FASTag", amountPaise = 4_200_00L, approvalStatus = "APPROVED"),
      Expense(id = "e2", tripId = trip.id, truckId = truck.id, category = "Driver batta", amountPaise = 2_400_00L, approvalStatus = "APPROVED"),
      Expense(id = "e3", tripId = trip.id, truckId = truck.id, category = "Unloading", amountPaise = 800_00L, approvalStatus = "APPROVED")
    )
    val payments = listOf(
      Payment(
        id = "p1",
        direction = "IN",
        partyType = "CUSTOMER",
        partyId = "cust_1",
        amountPaise = 10_000_00L,
        mode = "UPI",
        allocations = listOf(PaymentAllocation(targetType = "TRIP", targetId = trip.id, amountPaise = 10_000_00L))
      )
    )

    val summary = FleetCalculations.summarizeTrip(
      trip = trip,
      truck = truck,
      driver = driver,
      fuelEntries = fuels,
      expenses = expenses,
      payments = payments
    )

    assertEquals(42_400_00L, summary.totalFreightPaise)
    assertEquals(27_900_00L, summary.totalTripExpensesPaise)
    assertEquals(14_500_00L, summary.cashProfitPaise)
    assertEquals(32_400_00L, summary.balanceDuePaise)
    assertEquals("₹42,400", IndianFormatting.formatInr(summary.totalFreightPaise))
    assertEquals("₹14,500", IndianFormatting.formatInr(summary.cashProfitPaise))
    assertEquals("₹32,400", IndianFormatting.formatInr(summary.balanceDuePaise))
  }

  @Test
  fun freightTypesPerMtAndPerKm() {
    assertEquals(45_000_00L, FleetCalculations.calculateFreightAmountPaise("PER_MT", 2_500_00L, 18.0))
    assertEquals(55_000_00L, FleetCalculations.calculateFreightAmountPaise("PER_KM", 50_00L, 1100.0))
    assertEquals(42_000_00L, FleetCalculations.calculateFreightAmountPaise("FIXED", 42_000_00L, 1.0))
  }

  @Test
  fun allocatedFixedCostFollowsPart9Formula() {
    // Monthly EMI 45,000 + Insurance 36,000/12 (3,000) + Permit/Tax 12,000/12 (1,000) + Driver 11,000 = 60,000 / 30 days * 5 days = 10,000
    val fixed = FleetCalculations.calculateAllocatedFixedCostPaise(
      monthlyEmiPaise = 45_000_00L,
      annualInsurancePaise = 36_000_00L,
      annualPermitTaxPaise = 12_000_00L,
      driverMonthlyFixedSalaryPaise = 11_000_00L,
      tripDays = 5,
      daysInMonth = 30
    )
    assertEquals(10_000_00L, fixed)
  }

  @Test
  fun dieselMileageBetweenFullTanksIncludesPartialFills() {
    val entries = listOf(
      FuelEntry(id = "1", odometer = 10_000L, litres = 100.0, fullTank = true, approvalStatus = "APPROVED"),
      FuelEntry(id = "2", odometer = 10_300L, litres = 50.0, fullTank = false, approvalStatus = "APPROVED"),
      FuelEntry(id = "3", odometer = 10_800L, litres = 150.0, fullTank = true, approvalStatus = "APPROVED")
    )
    // (10,800 - 10,000) / (50 + 150) = 800 / 200 = 4.0 km/l
    val mileage = FleetCalculations.calculateTruckMileageKmPerL(entries)
    assertEquals(4.0, mileage, 0.001)
  }

  @Test
  fun customerOutstandingAndAgeingBuckets() {
    val cust = Customer(
      id = "c1",
      name = "Morbi Ceramics",
      openingBalancePaise = 5_000_00L,
      openingBalanceOwedByCustomer = true,
      creditDays = 30L
    )
    val trips = listOf(
      Trip(id = "t1", customerId = "c1", startDate = "01-01-2026", freightAmountPaise = 40_000_00L, status = "CLOSED"),
      Trip(id = "t2", customerId = "c1", startDate = "01-03-2026", freightAmountPaise = 20_000_00L, status = "DELIVERED")
    )
    val payments = listOf(
      Payment(
        id = "p1",
        direction = "IN",
        partyType = "CUSTOMER",
        partyId = "c1",
        amountPaise = 15_000_00L,
        tdsPaise = 1_000_00L,
        allocations = listOf(PaymentAllocation("TRIP", "t1", 15_000_00L))
      )
    )

    // Opening 5,000 + Freight 60,000 - (15,000 + 1,000) = 49,000
    val outstanding = FleetCalculations.calculateCustomerOutstandingPaise(cust, trips, payments)
    assertEquals(49_000_00L, outstanding)

    // Today = 15-03-2026 -> t1 is 73 days old (25,000 due, overdue > 30), t2 is 14 days old (20,000 due)
    val ageing = FleetCalculations.calculateCustomerAgeing(cust, trips, payments, todayDate = "15-03-2026")
    assertEquals(20_000_00L, ageing.bucket0to30Paise)
    assertEquals(25_000_00L, ageing.bucket61to90Paise)
    assertEquals(25_000_00L, ageing.overduePaise)
  }

  @Test
  fun driverAdvanceBalanceAndSalaryPayable() {
    val driver = Driver(
      id = "d1",
      payType = "DAILY",
      payRatePaise = 800_00L,
      battaPerDayPaise = 300_00L,
      openingAdvancePaise = 2_000_00L
    )
    val ledger = listOf(
      DriverLedgerEntry(id = "l1", driverId = "d1", entryType = "ADVANCE", amountPaise = 3_000_00L),
      DriverLedgerEntry(id = "l2", driverId = "d1", entryType = "RECOVERY", amountPaise = 1_000_00L)
    )
    // 2,000 + 3,000 - 1,000 = 4,000
    assertEquals(4_000_00L, FleetCalculations.calculateDriverAdvanceBalancePaise(driver, ledger))

    val attendance = listOf(
      AttendanceRecord(id = "a1", personId = "d1", attDate = "01-03-2026", status = "PRESENT"),
      AttendanceRecord(id = "a2", personId = "d1", attDate = "02-03-2026", status = "ON_TRIP"),
      AttendanceRecord(id = "a3", personId = "d1", attDate = "03-03-2026", status = "HALF")
    )
    // 2.5 days * (800 + 300) + 500 bonus - 200 ded - 1,000 adv = 2,750 + 500 - 1,200 = 2,050
    val salary = FleetCalculations.calculateSalaryPayablePaise(
      driver = driver,
      tripsInMonth = emptyList(),
      attendanceInMonth = attendance,
      bonusPaise = 500_00L,
      deductionsPaise = 200_00L,
      advanceRecoveryPaise = 1_000_00L
    )
    assertEquals(2_050_00L, salary)
  }

  @Test
  fun fastagCsvParserMatchesTrucksAndFlagsDuplicates() {
    val trucks = listOf(Truck(id = "t1", regNo = "GJ36AB4521"))
    val trips = listOf(Trip(id = "tr1", truckId = "t1", status = "RUNNING", startDate = "10-03-2026"))
    val existing = listOf(Expense(id = "e1", fastagTxnId = "FTG1001"))

    val csv = """
      txn_id,vehicle_no,date,plaza,amount
      FTG1001,GJ36AB4521,10-03-2026,Bamanbore Toll,420
      FTG1002,GJ36AB4521,10-03-2026,Ajmer Toll,680.50
    """.trimIndent()

    val rows = FleetCalculations.parseFastagCsv(csv, trucks, trips, existing)
    assertEquals(2, rows.size)
    assertTrue(rows[0].isDuplicate)
    assertFalse(rows[1].isDuplicate)
    assertEquals("t1", rows[1].matchedTruckId)
    assertEquals("tr1", rows[1].matchedTripId)
    assertEquals(680_50L, rows[1].amountPaise)
  }

  @Test
  fun indianFormattingAndValidatorsMatchSpec() {
    assertEquals("₹1,25,000", IndianFormatting.formatInr(125_000_00L))
    assertEquals("₹12,34,567.50", IndianFormatting.formatInr(1_234_567_50L))
    assertEquals("-₹4,500", IndianFormatting.formatInr(-4_500_00L))
    assertTrue(IndianFormatting.isValidVehicleRegNo("GJ36AB4521"))
    assertFalse(IndianFormatting.isValidVehicleRegNo("GJ36123"))
    assertTrue(IndianFormatting.isValidMobile("9876543210"))
    assertFalse(IndianFormatting.isValidMobile("1234567890"))
    assertTrue(IndianFormatting.isValidGstin("24AABCU9603R1ZM"))
    assertFalse(IndianFormatting.isValidGstin("INVALIDGSTIN"))
  }
}
