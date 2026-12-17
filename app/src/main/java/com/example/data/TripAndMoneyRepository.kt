package com.example.data

import android.content.Context
import com.example.domain.FastagParsedRow
import com.example.domain.IndianFormatting
import com.example.model.AccountEntry
import com.example.model.AppNotification
import com.example.model.AuditLog
import com.example.model.BankAccount
import com.example.model.Bilty
import com.example.model.Booking
import com.example.model.Challan
import com.example.model.ComplianceDocument
import com.example.model.Customer
import com.example.model.Driver
import com.example.model.DriverLedgerEntry
import com.example.model.Expense
import com.example.model.FuelEntry
import com.example.model.Invoice
import com.example.model.MaintenanceRecord
import com.example.model.Payment
import com.example.model.PaymentAllocation
import com.example.model.SalaryRecord
import com.example.model.ServiceSchedule
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.Trip
import com.example.model.Truck
import com.example.model.TyreRecord
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.util.UUID

class TripAndMoneyRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(FirestoreProvider.getDatabase(context))

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  suspend fun createTripAndLink(
    businessId: String,
    members: List<String>,
    trip: Trip,
    cashAccountId: String,
    bankAccountId: String,
    generateBiltyNow: Boolean,
    biltyPrefix: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val tripRef = bizRef.collection("trips").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val payload = trip.copy(
        ownerUid = uid,
        memberUids = safeMembers
      )
      val batch = db.batch()
      batch.set(tripRef, payload.toWriteMap(isCreate = true))

      val truckStatus = if (trip.status == "RUNNING") "ON_TRIP" else "BOOKED"
      val driverStatus = if (trip.status == "RUNNING") "ON_TRIP" else "BOOKED"
      if (trip.truckId.isNotBlank()) {
        batch.update(
          bizRef.collection("trucks").document(trip.truckId),
          mapOf("status" to truckStatus, "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      if (trip.driverId.isNotBlank()) {
        batch.update(
          bizRef.collection("drivers").document(trip.driverId),
          mapOf("status" to driverStatus, "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      if (trip.bookingId.isNotBlank()) {
        batch.update(
          bizRef.collection("bookings").document(trip.bookingId),
          mapOf(
            "status" to "CONVERTED",
            "convertedTripId" to tripRef.id,
            "updatedAt" to FieldValue.serverTimestamp()
          )
        )
      }
      if (trip.customerAdvancePaise > 0L) {
        val payRef = bizRef.collection("payments").document()
        val accId = bankAccountId.ifBlank { cashAccountId }
        val payment = Payment(
          ownerUid = uid,
          memberUids = safeMembers,
          direction = "IN",
          partyType = "CUSTOMER",
          partyId = trip.customerId,
          amountPaise = trip.customerAdvancePaise,
          payDate = trip.startDate,
          mode = "UPI",
          reference = "Advance ${trip.tripNo}",
          accountId = accId,
          allocations = listOf(PaymentAllocation("TRIP", tripRef.id, trip.customerAdvancePaise)),
          notes = "Trip advance for ${trip.tripNo}"
        )
        batch.set(payRef, payment.toWriteMap(isCreate = true))
        if (accId.isNotBlank()) {
          val accEntry = AccountEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            accountId = accId,
            entryDate = trip.startDate,
            direction = "IN",
            amountPaise = trip.customerAdvancePaise,
            category = "Freight Advance",
            partyName = trip.consignorName.ifBlank { "Customer" },
            sourceType = "PAYMENT",
            sourceId = payRef.id,
            notes = "Advance on ${trip.tripNo}"
          )
          batch.set(bizRef.collection("account_entries").document(), accEntry.toWriteMap(isCreate = true))
        }
      }
      if (trip.driverCashGivenPaise > 0L && trip.driverId.isNotBlank()) {
        val walletRef = bizRef.collection("driver_ledger").document()
        batch.set(
          walletRef,
          DriverLedgerEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            driverId = trip.driverId,
            entryDate = trip.startDate,
            entryType = "TRIP_CASH",
            amountPaise = trip.driverCashGivenPaise,
            tripId = tripRef.id,
            recoveryPlan = "From trip",
            notes = "Trip cash for ${trip.tripNo}"
          ).toWriteMap(isCreate = true)
        )
        if (cashAccountId.isNotBlank()) {
          batch.set(
            bizRef.collection("account_entries").document(),
            AccountEntry(
              ownerUid = uid,
              memberUids = safeMembers,
              accountId = cashAccountId,
              entryDate = trip.startDate,
              direction = "OUT",
              amountPaise = trip.driverCashGivenPaise,
              category = "Driver Trip Cash",
              partyName = "Driver",
              sourceType = "TRIP_CASH",
              sourceId = walletRef.id,
              transfer = true,
              notes = "Cash handed to driver on ${trip.tripNo}"
            ).toWriteMap(isCreate = true)
          )
        }
      }
      if (generateBiltyNow) {
        val lrNo = "$biltyPrefix-${System.currentTimeMillis().toString().takeLast(5)}"
        val biltyRef = bizRef.collection("bilties").document()
        batch.set(
          biltyRef,
          Bilty(
            ownerUid = uid,
            memberUids = safeMembers,
            tripId = tripRef.id,
            lrNo = lrNo,
            lrDate = trip.startDate,
            consignorName = trip.consignorName,
            consigneeName = trip.consigneeName,
            fromPlace = trip.fromPlace,
            toPlace = trip.toPlace,
            material = trip.material,
            weightMt = trip.weightMt,
            packages = trip.packages,
            freightAmountPaise = trip.freightAmountPaise,
            trackingToken = UUID.randomUUID().toString().take(8).uppercase()
          ).toWriteMap(isCreate = true)
        )
      }
      batch.set(
        bizRef.collection("audit_logs").document(),
        AuditLog(
          ownerUid = uid,
          memberUids = safeMembers,
          actorUid = uid,
          actorName = auth.currentUser?.displayName ?: "Owner",
          entity = "TRIP",
          entityId = tripRef.id,
          action = "CREATE",
          summary = "Created trip ${trip.tripNo} (${trip.fromPlace} -> ${trip.toPlace})"
        ).toWriteMap()
      )
      batch.commit().await()
      Result.success(tripRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun startBookedTrip(businessId: String, trip: Trip, startOdometer: Long, loadingPhotoUri: String): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val tripRef = bizRef.collection("trips").document(trip.id)
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(
        tripRef,
        mapOf(
          "status" to "RUNNING",
          "currentStage" to "LOADING",
          "startOdometer" to startOdometer,
          "loadingPhotoUri" to loadingPhotoUri,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (trip.truckId.isNotBlank()) {
        batch.update(bizRef.collection("trucks").document(trip.truckId), mapOf("status" to "ON_TRIP", "currentOdometer" to startOdometer, "updatedAt" to FieldValue.serverTimestamp()))
      }
      if (trip.driverId.isNotBlank()) {
        batch.update(bizRef.collection("drivers").document(trip.driverId), mapOf("status" to "ON_TRIP", "updatedAt" to FieldValue.serverTimestamp()))
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateTripStage(businessId: String, tripId: String, stage: String, delayed: Boolean = false): Result<Unit> {
    val tripRef = db.collection("businesses").document(businessId).collection("trips").document(tripId)
    return try {
      requireUserId()
      tripRef.update(
        mapOf(
          "currentStage" to stage,
          "delayed" to delayed,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun deliverTripWithPod(
    businessId: String,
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
    receiverPhone: String
  ): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val tripRef = bizRef.collection("trips").document(trip.id)
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(
        tripRef,
        mapOf(
          "status" to "DELIVERED",
          "currentStage" to "DELIVERED",
          "deliveredAtMillis" to System.currentTimeMillis(),
          "endOdometer" to endOdometer,
          "shortageQty" to shortageQty,
          "shortagePaise" to shortagePaise,
          "damageQty" to damageQty,
          "damagePaise" to damagePaise,
          "detentionDays" to detentionDays,
          "detentionChargePaise" to detentionChargePaise,
          "podUri" to podUri,
          "receiverName" to receiverName,
          "receiverPhone" to receiverPhone,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (trip.truckId.isNotBlank() && endOdometer > 0L) {
        batch.update(
          bizRef.collection("trucks").document(trip.truckId),
          mapOf("currentOdometer" to endOdometer, "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun closeTripAndSettle(
    businessId: String,
    members: List<String>,
    trip: Trip,
    closingRemarks: String,
    driverSettlementPaise: Long,
    finalPaymentReceivedPaise: Long,
    depositAccountId: String
  ): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val tripRef = bizRef.collection("trips").document(trip.id)
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val batch = db.batch()
      batch.update(
        tripRef,
        mapOf(
          "status" to "CLOSED",
          "closedAtMillis" to System.currentTimeMillis(),
          "closingRemarks" to closingRemarks,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (trip.truckId.isNotBlank()) {
        batch.update(
          bizRef.collection("trucks").document(trip.truckId),
          mapOf("status" to "AVAILABLE", "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      if (trip.driverId.isNotBlank()) {
        batch.update(
          bizRef.collection("drivers").document(trip.driverId),
          mapOf("status" to "ACTIVE", "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      if (finalPaymentReceivedPaise > 0L) {
        val payRef = bizRef.collection("payments").document()
        batch.set(
          payRef,
          Payment(
            ownerUid = uid,
            memberUids = safeMembers,
            direction = "IN",
            partyType = "CUSTOMER",
            partyId = trip.customerId,
            amountPaise = finalPaymentReceivedPaise,
            payDate = IndianFormatting.todayDateString(),
            mode = "Bank transfer",
            reference = "Final ${trip.tripNo}",
            accountId = depositAccountId,
            allocations = listOf(PaymentAllocation("TRIP", trip.id, finalPaymentReceivedPaise)),
            notes = "Trip closure receipt"
          ).toWriteMap(isCreate = true)
        )
        if (depositAccountId.isNotBlank()) {
          batch.set(
            bizRef.collection("account_entries").document(),
            AccountEntry(
              ownerUid = uid,
              memberUids = safeMembers,
              accountId = depositAccountId,
              entryDate = IndianFormatting.todayDateString(),
              direction = "IN",
              amountPaise = finalPaymentReceivedPaise,
              category = "Freight Receipt",
              partyName = trip.consignorName.ifBlank { "Customer" },
              sourceType = "PAYMENT",
              sourceId = payRef.id,
              notes = "Final settlement ${trip.tripNo}"
            ).toWriteMap(isCreate = true)
          )
        }
      }
      if (driverSettlementPaise != 0L && trip.driverId.isNotBlank()) {
        batch.set(
          bizRef.collection("driver_ledger").document(),
          DriverLedgerEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            driverId = trip.driverId,
            entryDate = IndianFormatting.todayDateString(),
            entryType = if (driverSettlementPaise > 0L) "RECOVERY" else "BATTA",
            amountPaise = kotlin.math.abs(driverSettlementPaise),
            tripId = trip.id,
            recoveryPlan = "Trip close",
            notes = "Settlement on ${trip.tripNo}"
          ).toWriteMap(isCreate = true)
        )
      }
      batch.set(
        bizRef.collection("audit_logs").document(),
        AuditLog(
          ownerUid = uid,
          memberUids = safeMembers,
          actorUid = uid,
          actorName = auth.currentUser?.displayName ?: "Owner",
          entity = "TRIP",
          entityId = trip.id,
          action = "CLOSE",
          summary = "Closed trip ${trip.tripNo}"
        ).toWriteMap()
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun cancelTrip(businessId: String, members: List<String>, trip: Trip, reason: String): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val tripRef = bizRef.collection("trips").document(trip.id)
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(
        tripRef,
        mapOf(
          "status" to "CANCELLED",
          "notes" to "Cancelled: $reason",
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (trip.truckId.isNotBlank()) {
        batch.update(bizRef.collection("trucks").document(trip.truckId), mapOf("status" to "AVAILABLE", "updatedAt" to FieldValue.serverTimestamp()))
      }
      if (trip.driverId.isNotBlank()) {
        batch.update(bizRef.collection("drivers").document(trip.driverId), mapOf("status" to "ACTIVE", "updatedAt" to FieldValue.serverTimestamp()))
      }
      batch.set(
        bizRef.collection("audit_logs").document(),
        AuditLog(
          ownerUid = uid,
          memberUids = members.ifEmpty { listOf(uid) },
          actorUid = uid,
          actorName = auth.currentUser?.displayName ?: "Owner",
          entity = "TRIP",
          entityId = trip.id,
          action = "CANCEL",
          summary = "Cancelled trip ${trip.tripNo}: $reason"
        ).toWriteMap()
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tripRef.path)
      Result.failure(e)
    }
  }

  suspend fun addFuelEntry(
    businessId: String,
    members: List<String>,
    entry: FuelEntry,
    cashAccountId: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val fuelRef = bizRef.collection("fuel_entries").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val payload = entry.copy(
        ownerUid = uid,
        memberUids = safeMembers
      )
      val batch = db.batch()
      batch.set(fuelRef, payload.toWriteMap(isCreate = true))

      if (payload.approvalStatus == "APPROVED") {
        if (payload.truckId.isNotBlank() && payload.odometer > 0L) {
          batch.update(
            bizRef.collection("trucks").document(payload.truckId),
            mapOf("currentOdometer" to payload.odometer, "updatedAt" to FieldValue.serverTimestamp())
          )
        }
        if (!payload.paymentMode.contains("Credit", ignoreCase = true) &&
          !payload.paidBy.contains("Driver", ignoreCase = true) &&
          cashAccountId.isNotBlank()
        ) {
          batch.set(
            bizRef.collection("account_entries").document(),
            AccountEntry(
              ownerUid = uid,
              memberUids = safeMembers,
              accountId = cashAccountId,
              entryDate = payload.fuelDate,
              direction = "OUT",
              amountPaise = payload.amountPaise,
              category = "Diesel",
              partyName = "Fuel Pump",
              sourceType = "FUEL",
              sourceId = fuelRef.id,
              notes = "${payload.litres}L diesel (${payload.paymentMode})"
            ).toWriteMap(isCreate = true)
          )
        }
      } else {
        batch.set(
          bizRef.collection("notifications").document(),
          AppNotification(
            ownerUid = uid,
            memberUids = safeMembers,
            notifType = "APPROVAL",
            title = "Driver Diesel Entry Pending",
            body = "${payload.litres}L diesel (${IndianFormatting.formatInr(payload.amountPaise)}) awaiting approval",
            refType = "FUEL",
            refId = fuelRef.id
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(fuelRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, fuelRef.path)
      Result.failure(e)
    }
  }

  suspend fun approveFuelEntry(businessId: String, entry: FuelEntry): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val ref = bizRef.collection("fuel_entries").document(entry.id)
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(ref, mapOf("approvalStatus" to "APPROVED", "updatedAt" to FieldValue.serverTimestamp()))
      if (entry.truckId.isNotBlank() && entry.odometer > 0L) {
        batch.update(
          bizRef.collection("trucks").document(entry.truckId),
          mapOf("currentOdometer" to entry.odometer, "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun rejectFuelEntry(businessId: String, entryId: String, reason: String): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("fuel_entries").document(entryId)
    return try {
      requireUserId()
      ref.update(
        mapOf(
          "approvalStatus" to "REJECTED",
          "rejectionReason" to reason,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun addExpense(
    businessId: String,
    members: List<String>,
    expense: Expense,
    cashAccountId: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val expRef = bizRef.collection("expenses").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val payload = expense.copy(ownerUid = uid, memberUids = safeMembers)
      val batch = db.batch()
      batch.set(expRef, payload.toWriteMap(isCreate = true))
      if (payload.approvalStatus == "APPROVED") {
        if (!payload.paymentMode.contains("Credit", ignoreCase = true) &&
          !payload.paidBy.contains("Driver", ignoreCase = true) &&
          cashAccountId.isNotBlank()
        ) {
          batch.set(
            bizRef.collection("account_entries").document(),
            AccountEntry(
              ownerUid = uid,
              memberUids = safeMembers,
              accountId = cashAccountId,
              entryDate = payload.expDate,
              direction = "OUT",
              amountPaise = payload.amountPaise,
              category = payload.category,
              partyName = payload.paidBy,
              sourceType = "EXPENSE",
              sourceId = expRef.id,
              notes = payload.notes.ifBlank { payload.category }
            ).toWriteMap(isCreate = true)
          )
        }
      } else {
        batch.set(
          bizRef.collection("notifications").document(),
          AppNotification(
            ownerUid = uid,
            memberUids = safeMembers,
            notifType = "APPROVAL",
            title = "Driver Expense Pending",
            body = "${payload.category} (${IndianFormatting.formatInr(payload.amountPaise)}) awaiting approval",
            refType = "EXPENSE",
            refId = expRef.id
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(expRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, expRef.path)
      Result.failure(e)
    }
  }

  suspend fun approveExpense(businessId: String, expenseId: String): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("expenses").document(expenseId)
    return try {
      requireUserId()
      ref.update(mapOf("approvalStatus" to "APPROVED", "updatedAt" to FieldValue.serverTimestamp())).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun rejectExpense(businessId: String, expenseId: String, reason: String): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("expenses").document(expenseId)
    return try {
      requireUserId()
      ref.update(
        mapOf(
          "approvalStatus" to "REJECTED",
          "rejectionReason" to reason,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun importFastagRows(
    businessId: String,
    members: List<String>,
    rows: List<FastagParsedRow>
  ): Result<Int> {
    val bizRef = db.collection("businesses").document(businessId)
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val newRows = rows.filter { !it.isDuplicate && it.amountPaise > 0L }
      if (newRows.isEmpty()) return Result.success(0)
      val batch = db.batch()
      for (row in newRows) {
        val expRef = bizRef.collection("expenses").document()
        batch.set(
          expRef,
          Expense(
            ownerUid = uid,
            memberUids = safeMembers,
            scope = if (!row.matchedTripId.isNullOrBlank()) "TRIP" else "TRUCK",
            category = "Toll / FASTag",
            truckId = row.matchedTruckId.orEmpty(),
            tripId = row.matchedTripId.orEmpty(),
            expDate = row.txnDate.ifBlank { IndianFormatting.todayDateString() },
            amountPaise = row.amountPaise,
            paymentMode = "FASTag",
            paidBy = "Owner",
            source = "FASTAG",
            fastagTxnId = row.txnId,
            approvalStatus = "APPROVED",
            notes = "${row.plaza} (${row.vehicleRegNo})"
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(newRows.size)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "businesses/$businessId/expenses")
      Result.failure(e)
    }
  }

  suspend fun addMaintenanceAndExpense(
    businessId: String,
    members: List<String>,
    record: MaintenanceRecord,
    cashAccountId: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val maintRef = bizRef.collection("maintenance").document()
    val expRef = bizRef.collection("expenses").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val batch = db.batch()
      val maintPayload = record.copy(ownerUid = uid, memberUids = safeMembers, expenseId = expRef.id)
      batch.set(maintRef, maintPayload.toWriteMap(isCreate = true))
      batch.set(
        expRef,
        Expense(
          ownerUid = uid,
          memberUids = safeMembers,
          scope = "TRUCK",
          category = "Minor repair",
          truckId = record.truckId,
          supplierId = record.supplierId,
          expDate = record.serviceDate,
          amountPaise = record.totalAmountPaise,
          paymentMode = if (record.paymentStatus.equals("Credit", ignoreCase = true)) "Credit" else "Cash",
          paidBy = if (record.paymentStatus.equals("Credit", ignoreCase = true)) "Credit" else "Owner",
          source = "MAINTENANCE",
          sourceRefId = maintRef.id,
          approvalStatus = "APPROVED",
          notes = "${record.serviceType}: ${record.partsSummary}"
        ).toWriteMap(isCreate = true)
      )
      if (record.inWorkshop && record.truckId.isNotBlank()) {
        batch.update(
          bizRef.collection("trucks").document(record.truckId),
          mapOf("status" to "IN_WORKSHOP", "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      if (!record.paymentStatus.equals("Credit", ignoreCase = true) && cashAccountId.isNotBlank()) {
        batch.set(
          bizRef.collection("account_entries").document(),
          AccountEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            accountId = cashAccountId,
            entryDate = record.serviceDate,
            direction = "OUT",
            amountPaise = record.totalAmountPaise,
            category = "Maintenance",
            partyName = record.serviceType,
            sourceType = "MAINTENANCE",
            sourceId = maintRef.id,
            notes = record.partsSummary
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(maintRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, maintRef.path)
      Result.failure(e)
    }
  }

  suspend fun markTruckBackOnRoad(businessId: String, maintId: String, truckId: String): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    return try {
      requireUserId()
      val batch = db.batch()
      batch.update(
        bizRef.collection("maintenance").document(maintId),
        mapOf(
          "inWorkshop" to false,
          "workshopTo" to IndianFormatting.todayDateString(),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      if (truckId.isNotBlank()) {
        batch.update(
          bizRef.collection("trucks").document(truckId),
          mapOf("status" to "AVAILABLE", "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/maintenance/$maintId")
      Result.failure(e)
    }
  }

  suspend fun saveTyre(businessId: String, members: List<String>, tyre: TyreRecord): Result<String> {
    val ref = db.collection("businesses").document(businessId).collection("tyres").document()
    return try {
      val uid = requireUserId()
      val payload = tyre.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) })
      ref.set(payload.toWriteMap(isCreate = true)).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun updateTyreStatus(businessId: String, tyreId: String, status: String, retreadCount: Long): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("tyres").document(tyreId)
    return try {
      requireUserId()
      ref.update(
        mapOf(
          "status" to status,
          "retreadCount" to retreadCount,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun saveServiceSchedule(businessId: String, members: List<String>, schedule: ServiceSchedule): Result<String> {
    val ref = db.collection("businesses").document(businessId).collection("service_schedules").document()
    return try {
      val uid = requireUserId()
      val payload = schedule.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) })
      ref.set(payload.toWriteMap(isCreate = true)).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun recordPayment(
    businessId: String,
    members: List<String>,
    payment: Payment,
    partyName: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val payRef = bizRef.collection("payments").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val payload = payment.copy(ownerUid = uid, memberUids = safeMembers)
      val batch = db.batch()
      batch.set(payRef, payload.toWriteMap(isCreate = true))
      if (payload.accountId.isNotBlank() && payload.chequeStatus != "BOUNCED") {
        batch.set(
          bizRef.collection("account_entries").document(),
          AccountEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            accountId = payload.accountId,
            entryDate = payload.payDate,
            direction = payload.direction,
            amountPaise = payload.amountPaise,
            category = if (payload.direction == "IN") "Freight Receipt" else "Supplier Payment",
            partyName = partyName,
            sourceType = "PAYMENT",
            sourceId = payRef.id,
            notes = "${payload.mode} ${payload.reference}".trim()
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(payRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, payRef.path)
      Result.failure(e)
    }
  }

  suspend fun updateChequeStatus(
    businessId: String,
    paymentId: String,
    newStatus: String,
    bounceChargePaise: Long
  ): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("payments").document(paymentId)
    return try {
      requireUserId()
      ref.update(
        mapOf(
          "chequeStatus" to newStatus,
          "bounceChargePaise" to bounceChargePaise,
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun paySalaryAndPost(
    businessId: String,
    members: List<String>,
    salary: SalaryRecord,
    driverName: String,
    accountId: String,
    payMode: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val salRef = bizRef.collection("salaries").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val batch = db.batch()
      batch.set(salRef, salary.copy(ownerUid = uid, memberUids = safeMembers).toWriteMap(isCreate = true))
      batch.set(
        bizRef.collection("expenses").document(),
        Expense(
          ownerUid = uid,
          memberUids = safeMembers,
          scope = "BUSINESS",
          category = "Staff salary",
          driverId = salary.personId,
          expDate = IndianFormatting.todayDateString(),
          amountPaise = (salary.grossPaise + salary.battaPaise + salary.bonusPaise - salary.deductionsPaise).coerceAtLeast(0L),
          paymentMode = payMode,
          paidBy = "Owner",
          source = "SALARY",
          sourceRefId = salRef.id,
          approvalStatus = "APPROVED",
          notes = "Salary ${salary.monthKey} - $driverName"
        ).toWriteMap(isCreate = true)
      )
      if (salary.advanceRecoveryPaise > 0L) {
        batch.set(
          bizRef.collection("driver_ledger").document(),
          DriverLedgerEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            driverId = salary.personId,
            entryDate = IndianFormatting.todayDateString(),
            entryType = "RECOVERY",
            amountPaise = salary.advanceRecoveryPaise,
            recoveryPlan = "From salary ${salary.monthKey}",
            notes = "Advance recovered from salary"
          ).toWriteMap(isCreate = true)
        )
      }
      if (salary.paidAmountPaise > 0L && accountId.isNotBlank()) {
        batch.set(
          bizRef.collection("account_entries").document(),
          AccountEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            accountId = accountId,
            entryDate = IndianFormatting.todayDateString(),
            direction = "OUT",
            amountPaise = salary.paidAmountPaise,
            category = "Salary Paid",
            partyName = driverName,
            sourceType = "SALARY",
            sourceId = salRef.id,
            notes = "Salary payout ${salary.monthKey} ($payMode)"
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(salRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, salRef.path)
      Result.failure(e)
    }
  }

  suspend fun addBankAccount(businessId: String, members: List<String>, account: BankAccount): Result<String> {
    val ref = db.collection("businesses").document(businessId).collection("accounts").document()
    return try {
      val uid = requireUserId()
      ref.set(account.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) }).toWriteMap(isCreate = true)).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun addManualAccountEntry(businessId: String, members: List<String>, entry: AccountEntry): Result<String> {
    val ref = db.collection("businesses").document(businessId).collection("account_entries").document()
    return try {
      val uid = requireUserId()
      ref.set(entry.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) }).toWriteMap(isCreate = true)).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun transferFunds(
    businessId: String,
    members: List<String>,
    fromAccountId: String,
    toAccountId: String,
    amountPaise: Long,
    date: String,
    notes: String
  ): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val transferId = UUID.randomUUID().toString().take(12)
      val batch = db.batch()
      batch.set(
        bizRef.collection("account_entries").document(),
        AccountEntry(
          ownerUid = uid,
          memberUids = safeMembers,
          accountId = fromAccountId,
          entryDate = date,
          direction = "OUT",
          amountPaise = amountPaise,
          category = "Contra Transfer",
          partyName = "Internal Transfer",
          sourceType = "TRANSFER",
          sourceId = transferId,
          transfer = true,
          notes = notes
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        bizRef.collection("account_entries").document(),
        AccountEntry(
          ownerUid = uid,
          memberUids = safeMembers,
          accountId = toAccountId,
          entryDate = date,
          direction = "IN",
          amountPaise = amountPaise,
          category = "Contra Transfer",
          partyName = "Internal Transfer",
          sourceType = "TRANSFER",
          sourceId = transferId,
          transfer = true,
          notes = notes
        ).toWriteMap(isCreate = true)
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "businesses/$businessId/account_entries")
      Result.failure(e)
    }
  }

  suspend fun saveComplianceDocument(
    businessId: String,
    members: List<String>,
    doc: ComplianceDocument,
    recordAsExpense: Boolean,
    cashAccountId: String
  ): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val ref = bizRef.collection("documents").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val batch = db.batch()
      batch.set(ref, doc.copy(ownerUid = uid, memberUids = safeMembers).toWriteMap(isCreate = true))
      if (recordAsExpense && doc.renewalCostPaise > 0L) {
        val cat = when {
          doc.docType.contains("Insurance", ignoreCase = true) -> "Insurance"
          doc.docType.contains("Permit", ignoreCase = true) -> "Permit"
          else -> "Other"
        }
        batch.set(
          bizRef.collection("expenses").document(),
          Expense(
            ownerUid = uid,
            memberUids = safeMembers,
            scope = if (doc.ownerType == "TRUCK") "TRUCK" else "BUSINESS",
            category = cat,
            truckId = if (doc.ownerType == "TRUCK") doc.ownerRefId else "",
            expDate = doc.issueDate.ifBlank { IndianFormatting.todayDateString() },
            amountPaise = doc.renewalCostPaise,
            paymentMode = "Bank transfer",
            paidBy = "Owner",
            source = "DOCUMENT",
            sourceRefId = ref.id,
            approvalStatus = "APPROVED",
            notes = "${doc.docType} ${doc.docNo}"
          ).toWriteMap(isCreate = true)
        )
        if (cashAccountId.isNotBlank()) {
          batch.set(
            bizRef.collection("account_entries").document(),
            AccountEntry(
              ownerUid = uid,
              memberUids = safeMembers,
              accountId = cashAccountId,
              entryDate = doc.issueDate.ifBlank { IndianFormatting.todayDateString() },
              direction = "OUT",
              amountPaise = doc.renewalCostPaise,
              category = cat,
              partyName = doc.docType,
              sourceType = "DOCUMENT",
              sourceId = ref.id,
              notes = doc.docNo
            ).toWriteMap(isCreate = true)
          )
        }
      }
      batch.commit().await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun saveChallan(businessId: String, members: List<String>, challan: Challan): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val ref = bizRef.collection("challans").document()
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val batch = db.batch()
      batch.set(ref, challan.copy(ownerUid = uid, memberUids = safeMembers).toWriteMap(isCreate = true))
      if (challan.borneBy == "DRIVER" && challan.driverId.isNotBlank() && challan.amountPaise > 0L) {
        batch.set(
          bizRef.collection("driver_ledger").document(),
          DriverLedgerEntry(
            ownerUid = uid,
            memberUids = safeMembers,
            driverId = challan.driverId,
            entryDate = challan.challanDate,
            entryType = "FINE",
            amountPaise = challan.amountPaise,
            recoveryPlan = "From salary",
            notes = "Challan ${challan.challanNo}"
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun updateChallanStatus(businessId: String, challanId: String, status: String): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("challans").document(challanId)
    return try {
      requireUserId()
      ref.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun generateBilty(businessId: String, members: List<String>, bilty: Bilty, currentNextLr: Long): Result<String> {
    val bizRef = db.collection("businesses").document(businessId)
    val ref = bizRef.collection("bilties").document()
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.set(ref, bilty.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) }).toWriteMap(isCreate = true))
      batch.update(bizRef, mapOf("nextLrNumber" to (currentNextLr + 1L), "updatedAt" to FieldValue.serverTimestamp()))
      batch.commit().await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun createInvoice(businessId: String, members: List<String>, invoice: Invoice): Result<String> {
    val ref = db.collection("businesses").document(businessId).collection("invoices").document()
    return try {
      val uid = requireUserId()
      ref.set(invoice.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) }).toWriteMap(isCreate = true)).await()
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun updateInvoiceStatus(businessId: String, invoiceId: String, status: String): Result<Unit> {
    val ref = db.collection("businesses").document(businessId).collection("invoices").document(invoiceId)
    return try {
      requireUserId()
      ref.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun saveStaffMember(businessId: String, members: List<String>, staff: StaffMember): Result<String> {
    val isCreate = staff.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("staff")
    val ref = if (isCreate) coll.document() else coll.document(staff.id)
    return try {
      val uid = requireUserId()
      if (isCreate) {
        ref.set(staff.copy(ownerUid = uid, memberUids = members.ifEmpty { listOf(uid) }).toWriteMap(isCreate = true)).await()
      } else {
        val map = staff.toWriteMap(isCreate = false).toMutableMap()
        map.remove("ownerUid")
        ref.update(map).await()
      }
      Result.success(ref.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, ref.path)
      Result.failure(e)
    }
  }

  suspend fun markAllNotificationsRead(businessId: String, notificationIds: List<String>): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    return try {
      requireUserId()
      val batch = db.batch()
      notificationIds.forEach { id ->
        batch.update(
          bizRef.collection("notifications").document(id),
          mapOf("read" to true, "updatedAt" to FieldValue.serverTimestamp())
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/notifications")
      Result.failure(e)
    }
  }

  /**
   * Optional user-triggered sample data loader matching the exact Patel Roadlines example (PRD Part 7.3).
   */
  suspend fun seedPatelRoadlinesDemoData(
    businessId: String,
    members: List<String>,
    cashAccountId: String,
    bankAccountId: String
  ): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    return try {
      val uid = requireUserId()
      val safeMembers = members.ifEmpty { listOf(uid) }
      val today = IndianFormatting.todayDateString()
      val expCal = IndianFormatting.formatMillisToDate(System.currentTimeMillis() + 12L * 24 * 60 * 60 * 1000)

      val truckRef1 = bizRef.collection("trucks").document()
      val truckRef2 = bizRef.collection("trucks").document()
      val driverRef1 = bizRef.collection("drivers").document()
      val custRef1 = bizRef.collection("customers").document()
      val pumpRef = bizRef.collection("suppliers").document()
      val tripRef = bizRef.collection("trips").document()
      val fuelRef = bizRef.collection("fuel_entries").document()
      val expTollRef = bizRef.collection("expenses").document()
      val expBattaRef = bizRef.collection("expenses").document()
      val expUnloadRef = bizRef.collection("expenses").document()
      val docRef = bizRef.collection("documents").document()
      val payRef = bizRef.collection("payments").document()
      val biltyRef = bizRef.collection("bilties").document()

      val batch = db.batch()
      batch.set(
        truckRef1,
        Truck(
          ownerUid = uid,
          memberUids = safeMembers,
          regNo = "GJ36AB4521",
          nickname = "Raja 18MT",
          make = "Tata",
          model = "Signa 4225",
          bodyType = "Open body",
          capacityMt = 18.0,
          axles = 12L,
          emiAmountPaise = 4500000L,
          openingOdometer = 120000L,
          currentOdometer = 121150L,
          benchmarkMileage = 4.0,
          tankCapacityLiters = 400L,
          defaultDriverId = driverRef1.id,
          status = "AVAILABLE"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        truckRef2,
        Truck(
          ownerUid = uid,
          memberUids = safeMembers,
          regNo = "GJ12BW8809",
          nickname = "Kutch Express",
          make = "Ashok Leyland",
          model = "AVTR 4120",
          bodyType = "Container",
          capacityMt = 21.0,
          axles = 12L,
          emiAmountPaise = 4800000L,
          openingOdometer = 85000L,
          currentOdometer = 85400L,
          benchmarkMileage = 3.8,
          tankCapacityLiters = 400L,
          status = "AVAILABLE"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        driverRef1,
        Driver(
          ownerUid = uid,
          memberUids = safeMembers,
          name = "Rameshbhai Parmar",
          mobile = "9825011223",
          licenceNo = "GJ36-2018-004512",
          licenceClass = "HMV",
          licenceExpiry = expCal,
          joiningDate = "01-01-2024",
          payType = "MONTHLY",
          payRatePaise = 2200000L,
          battaPerDayPaise = 60000L,
          assignedTruckId = truckRef1.id,
          status = "ACTIVE"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        custRef1,
        Customer(
          ownerUid = uid,
          memberUids = safeMembers,
          name = "Suresh Patel (Morbi Ceramics)",
          company = "Morbi Ceramic House",
          customerType = "Factory",
          mobile = "9898012345",
          city = "Morbi",
          state = "Gujarat",
          creditDays = 30L,
          creditLimitPaise = 50000000L
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        pumpRef,
        Supplier(
          ownerUid = uid,
          memberUids = safeMembers,
          name = "Shree Ganesh IndianOil Pump",
          category = "FUEL_PUMP",
          mobile = "9725099887",
          city = "Beawar",
          creditDays = 15L
        ).toWriteMap(isCreate = true)
      )
      // Exact Part 7.3 example: Morbi -> Delhi, Freight 42,000 + Detention 1,000 - Damage 600 = 42,400
      batch.set(
        tripRef,
        Trip(
          ownerUid = uid,
          memberUids = safeMembers,
          tripNo = "T-2026-0145",
          customerId = custRef1.id,
          truckId = truckRef1.id,
          driverId = driverRef1.id,
          fromPlace = "Morbi",
          toPlace = "Delhi",
          distanceKm = 1150L,
          startDate = today,
          expectedDeliveryDate = today,
          deliveredAtMillis = System.currentTimeMillis(),
          closedAtMillis = System.currentTimeMillis(),
          startOdometer = 120000L,
          endOdometer = 121150L,
          material = "Tiles",
          weightMt = 18.0,
          packages = 450L,
          consignorName = "Morbi Ceramic House",
          consigneeName = "Delhi Marble Depot",
          freightType = "FIXED",
          freightRatePaise = 4200000L,
          freightQty = 1.0,
          freightAmountPaise = 4200000L,
          detentionChargePaise = 100000L,
          damageQty = 2.0,
          damagePaise = 60000L,
          customerAdvancePaise = 1000000L,
          driverCashGivenPaise = 500000L,
          driverBattaPerDayPaise = 60000L,
          status = "CLOSED",
          currentStage = "DELIVERED"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        fuelRef,
        FuelEntry(
          ownerUid = uid,
          memberUids = safeMembers,
          truckId = truckRef1.id,
          tripId = tripRef.id,
          driverId = driverRef1.id,
          supplierId = pumpRef.id,
          fuelDate = today,
          litres = 225.0,
          ratePaise = 9111L,
          amountPaise = 2050000L,
          odometer = 121150L,
          fullTank = true,
          paymentMode = "Credit at pump",
          paidBy = "Owner",
          approvalStatus = "APPROVED",
          mileageCalc = 4.1
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        expTollRef,
        Expense(
          ownerUid = uid,
          memberUids = safeMembers,
          scope = "TRIP",
          category = "Toll / FASTag",
          truckId = truckRef1.id,
          tripId = tripRef.id,
          driverId = driverRef1.id,
          expDate = today,
          amountPaise = 420000L,
          paymentMode = "FASTag",
          paidBy = "Owner",
          source = "FASTAG",
          approvalStatus = "APPROVED"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        expBattaRef,
        Expense(
          ownerUid = uid,
          memberUids = safeMembers,
          scope = "TRIP",
          category = "Driver batta",
          truckId = truckRef1.id,
          tripId = tripRef.id,
          driverId = driverRef1.id,
          expDate = today,
          amountPaise = 240000L,
          paymentMode = "Cash",
          paidBy = "Driver",
          approvalStatus = "APPROVED"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        expUnloadRef,
        Expense(
          ownerUid = uid,
          memberUids = safeMembers,
          scope = "TRIP",
          category = "Unloading",
          truckId = truckRef1.id,
          tripId = tripRef.id,
          driverId = driverRef1.id,
          expDate = today,
          amountPaise = 80000L,
          paymentMode = "Cash",
          paidBy = "Driver",
          approvalStatus = "APPROVED"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        payRef,
        Payment(
          ownerUid = uid,
          memberUids = safeMembers,
          direction = "IN",
          partyType = "CUSTOMER",
          partyId = custRef1.id,
          amountPaise = 1000000L,
          payDate = today,
          mode = "UPI",
          reference = "UPI-ADV-0145",
          accountId = bankAccountId.ifBlank { cashAccountId },
          allocations = listOf(PaymentAllocation("TRIP", tripRef.id, 1000000L)),
          notes = "Advance for Morbi -> Delhi"
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        docRef,
        ComplianceDocument(
          ownerUid = uid,
          memberUids = safeMembers,
          ownerType = "TRUCK",
          ownerRefId = truckRef1.id,
          docType = "Insurance",
          docNo = "POL-GJ36-9912",
          issueDate = today,
          expiryDate = expCal,
          renewalCostPaise = 4200000L
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        biltyRef,
        Bilty(
          ownerUid = uid,
          memberUids = safeMembers,
          tripId = tripRef.id,
          lrNo = "PR-101",
          lrDate = today,
          freightTerms = "To be billed",
          gstPayer = "Consignee (RCM)",
          consignorName = "Morbi Ceramic House",
          consigneeName = "Delhi Marble Depot",
          fromPlace = "Morbi",
          toPlace = "Delhi",
          material = "Tiles",
          weightMt = 18.0,
          packages = 450L,
          freightAmountPaise = 4240000L,
          trackingToken = "PR101M"
        ).toWriteMap(isCreate = true)
      )
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "businesses/$businessId")
      Result.failure(e)
    }
  }
}
