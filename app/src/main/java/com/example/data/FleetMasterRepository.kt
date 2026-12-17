package com.example.data

import android.content.Context
import com.example.domain.IndianFormatting
import com.example.model.AppNotification
import com.example.model.AttendanceRecord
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
import com.example.model.SalaryRecord
import com.example.model.ServiceSchedule
import com.example.model.StaffMember
import com.example.model.Supplier
import com.example.model.Trip
import com.example.model.Truck
import com.example.model.TyreRecord
import com.example.model.AccountEntry
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class FleetMasterRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(FirestoreProvider.getDatabase(context))

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

  fun <T> observeSubcollection(
    businessId: String,
    userId: String,
    collectionName: String,
    clazz: Class<T>
  ): Flow<List<T>> = flow {
    if (businessId.isBlank() || userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "businesses/$businessId/$collectionName"
    emitAll(
      db.collection("businesses").document(businessId).collection(collectionName)
        .whereArrayContains("memberUids", userId)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(clazz, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeTrucks(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "trucks", Truck::class.java).map { list -> list.filter { !it.archived } }

  fun observeDrivers(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "drivers", Driver::class.java).map { list -> list.filter { !it.archived } }

  fun observeCustomers(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "customers", Customer::class.java).map { list -> list.filter { !it.archived } }

  fun observeSuppliers(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "suppliers", Supplier::class.java).map { list -> list.filter { !it.archived } }

  fun observeBookings(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "bookings", Booking::class.java).map { list -> list.filter { !it.archived } }

  fun observeTrips(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "trips", Trip::class.java).map { list -> list.filter { !it.archived } }

  fun observeFuelEntries(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "fuel_entries", FuelEntry::class.java).map { list -> list.filter { !it.archived } }

  fun observeExpenses(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "expenses", Expense::class.java).map { list -> list.filter { !it.archived } }

  fun observeMaintenance(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "maintenance", MaintenanceRecord::class.java).map { list -> list.filter { !it.archived } }

  fun observeTyres(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "tyres", TyreRecord::class.java).map { list -> list.filter { !it.archived } }

  fun observeServiceSchedules(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "service_schedules", ServiceSchedule::class.java).map { list -> list.filter { !it.archived } }

  fun observePayments(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "payments", Payment::class.java).map { list -> list.filter { !it.archived } }

  fun observeInvoices(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "invoices", Invoice::class.java).map { list -> list.filter { !it.archived } }

  fun observeBilties(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "bilties", Bilty::class.java).map { list -> list.filter { !it.archived } }

  fun observeDriverLedger(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "driver_ledger", DriverLedgerEntry::class.java).map { list -> list.filter { !it.archived } }

  fun observeAttendance(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "attendance", AttendanceRecord::class.java).map { list -> list.filter { !it.archived } }

  fun observeSalaries(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "salaries", SalaryRecord::class.java).map { list -> list.filter { !it.archived } }

  fun observeAccounts(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "accounts", BankAccount::class.java).map { list -> list.filter { !it.archived } }

  fun observeAccountEntries(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "account_entries", AccountEntry::class.java).map { list -> list.filter { !it.archived } }

  fun observeDocuments(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "documents", ComplianceDocument::class.java).map { list -> list.filter { !it.archived } }

  fun observeChallans(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "challans", Challan::class.java).map { list -> list.filter { !it.archived } }

  fun observeStaff(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "staff", StaffMember::class.java).map { list -> list.filter { !it.archived } }

  fun observeAuditLogs(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "audit_logs", AuditLog::class.java)

  fun observeNotifications(businessId: String, uid: String) =
    observeSubcollection(businessId, uid, "notifications", AppNotification::class.java)

  suspend fun saveTruck(businessId: String, ownerUid: String, members: List<String>, truck: Truck): Result<String> {
    val isCreate = truck.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("trucks")
    val docRef = if (isCreate) coll.document() else coll.document(truck.id)
    return try {
      val uid = requireUserId()
      val payload = truck.copy(
        ownerUid = if (isCreate) uid else truck.ownerUid.ifBlank { ownerUid },
        memberUids = if (isCreate) members.ifEmpty { listOf(uid) } else truck.memberUids.ifEmpty { members }
      )
      if (isCreate) {
        docRef.set(payload.toWriteMap(isCreate = true)).await()
      } else {
        val updateMap = payload.toWriteMap(isCreate = false).toMutableMap()
        updateMap.remove("ownerUid")
        docRef.update(updateMap).await()
      }
      writeAudit(businessId, uid, members, "TRUCK", docRef.id, if (isCreate) "CREATE" else "UPDATE", "Truck ${payload.regNo}")
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun archiveTruck(businessId: String, truckId: String, members: List<String>, regNo: String): Result<Unit> {
    val docRef = db.collection("businesses").document(businessId).collection("trucks").document(truckId)
    return try {
      val uid = requireUserId()
      docRef.update(
        mapOf(
          "archived" to true,
          "status" to "INACTIVE",
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      writeAudit(businessId, uid, members, "TRUCK", truckId, "ARCHIVE", "Archived truck $regNo")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun correctTruckOdometer(
    businessId: String,
    truckId: String,
    newOdometer: Long,
    reason: String,
    members: List<String>
  ): Result<Unit> {
    val docRef = db.collection("businesses").document(businessId).collection("trucks").document(truckId)
    return try {
      val uid = requireUserId()
      docRef.update(
        mapOf(
          "currentOdometer" to newOdometer.coerceAtLeast(0L),
          "updatedAt" to FieldValue.serverTimestamp()
        )
      ).await()
      writeAudit(businessId, uid, members, "TRUCK", truckId, "ODOMETER_CORRECTION", "Odometer set to $newOdometer km: $reason")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveDriver(businessId: String, ownerUid: String, members: List<String>, driver: Driver): Result<String> {
    val isCreate = driver.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("drivers")
    val docRef = if (isCreate) coll.document() else coll.document(driver.id)
    return try {
      val uid = requireUserId()
      val payload = driver.copy(
        ownerUid = if (isCreate) uid else driver.ownerUid.ifBlank { ownerUid },
        memberUids = if (isCreate) members.ifEmpty { listOf(uid) } else driver.memberUids.ifEmpty { members }
      )
      if (isCreate) {
        docRef.set(payload.toWriteMap(isCreate = true)).await()
      } else {
        val updateMap = payload.toWriteMap(isCreate = false).toMutableMap()
        updateMap.remove("ownerUid")
        docRef.update(updateMap).await()
      }
      writeAudit(businessId, uid, members, "DRIVER", docRef.id, if (isCreate) "CREATE" else "UPDATE", "Driver ${payload.name}")
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun assignTruckToDriver(businessId: String, driverId: String, truckId: String, members: List<String>): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val driverRef = bizRef.collection("drivers").document(driverId)
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      batch.update(driverRef, mapOf("assignedTruckId" to truckId, "updatedAt" to FieldValue.serverTimestamp()))
      if (truckId.isNotBlank()) {
        batch.update(bizRef.collection("trucks").document(truckId), mapOf("defaultDriverId" to driverId, "updatedAt" to FieldValue.serverTimestamp()))
      }
      batch.commit().await()
      writeAudit(businessId, uid, members, "DRIVER", driverId, "ASSIGN_TRUCK", "Assigned truck $truckId")
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, driverRef.path)
      Result.failure(e)
    }
  }

  suspend fun markAttendance(
    businessId: String,
    ownerUid: String,
    members: List<String>,
    personId: String,
    attDate: String,
    status: String
  ): Result<Unit> {
    val safeId = "${personId}_${attDate}".replace(Regex("[^a-zA-Z0-9_-]"), "_")
    val docRef = db.collection("businesses").document(businessId).collection("attendance").document(safeId)
    return try {
      val uid = requireUserId()
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val record = AttendanceRecord(
          ownerUid = uid,
          memberUids = members.ifEmpty { listOf(uid) },
          personType = "DRIVER",
          personId = personId,
          attDate = attDate,
          status = status
        )
        docRef.set(record.toWriteMap(isCreate = true)).await()
      } else {
        docRef.update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp())).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun addDriverAdvance(
    businessId: String,
    members: List<String>,
    driver: Driver,
    amountPaise: Long,
    date: String,
    purpose: String,
    tripId: String,
    mode: String,
    accountId: String,
    recoveryPlan: String,
    notes: String
  ): Result<Unit> {
    val bizRef = db.collection("businesses").document(businessId)
    val ledgerRef = bizRef.collection("driver_ledger").document()
    return try {
      val uid = requireUserId()
      val batch = db.batch()
      val entryType = if (purpose.contains("Trip cash", ignoreCase = true)) "TRIP_CASH" else "ADVANCE"
      val ledger = DriverLedgerEntry(
        ownerUid = uid,
        memberUids = members.ifEmpty { listOf(uid) },
        driverId = driver.id,
        entryDate = date,
        entryType = entryType,
        amountPaise = amountPaise,
        tripId = tripId,
        recoveryPlan = recoveryPlan,
        notes = "$purpose${if (notes.isNotBlank()) " — $notes" else ""}"
      )
      batch.set(ledgerRef, ledger.toWriteMap(isCreate = true))

      if (accountId.isNotBlank()) {
        val accEntryRef = bizRef.collection("account_entries").document()
        batch.set(
          accEntryRef,
          AccountEntry(
            ownerUid = uid,
            memberUids = members.ifEmpty { listOf(uid) },
            accountId = accountId,
            entryDate = date,
            direction = "OUT",
            amountPaise = amountPaise,
            category = "Driver Advance",
            partyName = driver.name,
            sourceType = "DRIVER_ADVANCE",
            sourceId = ledgerRef.id,
            transfer = true, // Excluded from P&L per Part 9.3 Rule 1!
            notes = "$purpose ($mode)"
          ).toWriteMap(isCreate = true)
        )
      }
      batch.commit().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, ledgerRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveCustomer(businessId: String, ownerUid: String, members: List<String>, customer: Customer): Result<String> {
    val isCreate = customer.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("customers")
    val docRef = if (isCreate) coll.document() else coll.document(customer.id)
    return try {
      val uid = requireUserId()
      val payload = customer.copy(
        ownerUid = if (isCreate) uid else customer.ownerUid.ifBlank { ownerUid },
        memberUids = if (isCreate) members.ifEmpty { listOf(uid) } else customer.memberUids.ifEmpty { members }
      )
      if (isCreate) {
        docRef.set(payload.toWriteMap(isCreate = true)).await()
      } else {
        val map = payload.toWriteMap(isCreate = false).toMutableMap()
        map.remove("ownerUid")
        docRef.update(map).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun archiveCustomer(businessId: String, customerId: String): Result<Unit> {
    val docRef = db.collection("businesses").document(businessId).collection("customers").document(customerId)
    return try {
      requireUserId()
      docRef.update(mapOf("archived" to true, "updatedAt" to FieldValue.serverTimestamp())).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveSupplier(businessId: String, ownerUid: String, members: List<String>, supplier: Supplier): Result<String> {
    val isCreate = supplier.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("suppliers")
    val docRef = if (isCreate) coll.document() else coll.document(supplier.id)
    return try {
      val uid = requireUserId()
      val payload = supplier.copy(
        ownerUid = if (isCreate) uid else supplier.ownerUid.ifBlank { ownerUid },
        memberUids = if (isCreate) members.ifEmpty { listOf(uid) } else supplier.memberUids.ifEmpty { members }
      )
      if (isCreate) {
        docRef.set(payload.toWriteMap(isCreate = true)).await()
      } else {
        val map = payload.toWriteMap(isCreate = false).toMutableMap()
        map.remove("ownerUid")
        docRef.update(map).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveBooking(businessId: String, ownerUid: String, members: List<String>, booking: Booking): Result<String> {
    val isCreate = booking.id.isBlank()
    val coll = db.collection("businesses").document(businessId).collection("bookings")
    val docRef = if (isCreate) coll.document() else coll.document(booking.id)
    return try {
      val uid = requireUserId()
      val payload = booking.copy(
        ownerUid = if (isCreate) uid else booking.ownerUid.ifBlank { ownerUid },
        memberUids = if (isCreate) members.ifEmpty { listOf(uid) } else booking.memberUids.ifEmpty { members }
      )
      if (isCreate) {
        docRef.set(payload.toWriteMap(isCreate = true)).await()
      } else {
        val map = payload.toWriteMap(isCreate = false).toMutableMap()
        map.remove("ownerUid")
        docRef.update(map).await()
      }
      Result.success(docRef.id)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, if (isCreate) OperationType.CREATE else OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun writeAudit(
    businessId: String,
    uid: String,
    members: List<String>,
    entity: String,
    entityId: String,
    action: String,
    summary: String
  ) {
    runCatching {
      val ref = db.collection("businesses").document(businessId).collection("audit_logs").document()
      ref.set(
        AuditLog(
          ownerUid = uid,
          memberUids = members.ifEmpty { listOf(uid) },
          actorUid = uid,
          actorName = auth.currentUser?.displayName ?: "User",
          entity = entity,
          entityId = entityId,
          action = action,
          summary = summary.take(480)
        ).toWriteMap()
      ).await()
    }
  }
}
