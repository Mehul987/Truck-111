package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String, val displayName: String, val greeting: String) {
  EN("EN", "English", "Manage your fleet & khata easily"),
  HI("HI", "हिन्दी", "अपने ट्रक और खाते का पूरा हिसाब"),
  GU("GU", "ગુજરાતી", "તમારા ટ્રક અને ખાતાનો સંપૂર્ણ હિસાબ");

  companion object {
    fun fromCode(raw: String?): AppLanguage =
      entries.firstOrNull { it.code == raw } ?: EN
  }
}

enum class UserRole(val label: String) {
  OWNER("Owner"),
  MANAGER("Manager"),
  ACCOUNTANT("Accountant"),
  DRIVER("Driver");

  companion object {
    fun fromRaw(raw: String?): UserRole =
      entries.firstOrNull { it.name == raw } ?: OWNER
  }
}

enum class DateRangePreset {
  TODAY,
  YESTERDAY,
  THIS_WEEK,
  THIS_MONTH,
  LAST_MONTH,
  ALL_TIME
}

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val uid: String = "",
  val name: String = "",
  val email: String? = null,
  val mobile: String? = null,
  val language: String = "EN",
  val activeBusinessId: String? = null,
  val pinCode: String? = null,
  val largeText: Boolean = false,
  val activeMode: String = "OWNER",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "uid" to uid,
      "name" to name.ifBlank { "Fleet Owner" },
      "email" to email,
      "mobile" to mobile,
      "language" to language,
      "activeBusinessId" to activeBusinessId,
      "pinCode" to pinCode,
      "largeText" to largeText,
      "activeMode" to activeMode,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) {
      map["createdAt"] = FieldValue.serverTimestamp()
    }
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Business(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val businessType: String = "Fleet owner",
  val city: String = "",
  val state: String = "Gujarat",
  val gstin: String = "",
  val pan: String = "",
  val address: String = "",
  val biltyPrefix: String = "TK",
  val nextLrNumber: Long = 101L,
  val fyStartMonth: Long = 4L,
  val commissionAsDeduction: Boolean = false,
  val hideFreightFromDriver: Boolean = true,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "businessType" to businessType,
      "city" to city,
      "state" to state,
      "gstin" to gstin,
      "pan" to pan,
      "address" to address,
      "biltyPrefix" to biltyPrefix.ifBlank { "TK" },
      "nextLrNumber" to nextLrNumber.coerceAtLeast(1L),
      "fyStartMonth" to fyStartMonth.coerceIn(1L, 12L),
      "commissionAsDeduction" to commissionAsDeduction,
      "hideFreightFromDriver" to hideFreightFromDriver,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Truck(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val regNo: String = "",
  val nickname: String = "",
  val make: String = "Tata",
  val model: String = "",
  val year: Long = 2023L,
  val bodyType: String = "Open body",
  val capacityMt: Double = 16.0,
  val axles: Long = 6L,
  val fuelType: String = "Diesel",
  val ownership: String = "Own",
  val purchaseDate: String = "",
  val purchasePricePaise: Long = 0L,
  val emiAmountPaise: Long = 0L,
  val emiDay: Long = 5L,
  val financer: String = "",
  val openingOdometer: Long = 0L,
  val currentOdometer: Long = 0L,
  val benchmarkMileage: Double = 4.0,
  val tankCapacityLiters: Long = 350L,
  val fastagId: String = "",
  val gpsDeviceId: String = "",
  val defaultDriverId: String = "",
  val status: String = "AVAILABLE",
  val photoUri: String = "",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "regNo" to regNo.uppercase().trim(),
      "nickname" to nickname,
      "make" to make,
      "model" to model,
      "year" to year.coerceAtLeast(1970L),
      "bodyType" to bodyType.ifBlank { "Open body" },
      "capacityMt" to capacityMt.coerceAtLeast(0.0),
      "axles" to axles.coerceAtLeast(0L),
      "fuelType" to fuelType,
      "ownership" to ownership,
      "purchaseDate" to purchaseDate,
      "purchasePricePaise" to purchasePricePaise.coerceAtLeast(0L),
      "emiAmountPaise" to emiAmountPaise.coerceAtLeast(0L),
      "emiDay" to emiDay.coerceIn(1L, 31L),
      "financer" to financer,
      "openingOdometer" to openingOdometer.coerceAtLeast(0L),
      "currentOdometer" to currentOdometer.coerceAtLeast(0L),
      "benchmarkMileage" to benchmarkMileage.coerceAtLeast(0.0),
      "tankCapacityLiters" to tankCapacityLiters.coerceAtLeast(0L),
      "fastagId" to fastagId,
      "gpsDeviceId" to gpsDeviceId,
      "defaultDriverId" to defaultDriverId,
      "status" to status,
      "photoUri" to photoUri,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Driver(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val mobile: String = "",
  val altMobile: String = "",
  val photoUri: String = "",
  val dob: String = "",
  val address: String = "",
  val city: String = "",
  val state: String = "",
  val aadhaarLast4: String = "",
  val emergencyContactName: String = "",
  val emergencyContactPhone: String = "",
  val licenceNo: String = "",
  val licenceClass: String = "HMV",
  val licenceExpiry: String = "",
  val joiningDate: String = "",
  val payType: String = "MONTHLY",
  val payRatePaise: Long = 0L,
  val battaPerDayPaise: Long = 0L,
  val openingAdvancePaise: Long = 0L,
  val bankUpi: String = "",
  val assignedTruckId: String = "",
  val status: String = "ACTIVE",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "mobile" to mobile,
      "altMobile" to altMobile,
      "photoUri" to photoUri,
      "dob" to dob,
      "address" to address,
      "city" to city,
      "state" to state,
      "aadhaarLast4" to aadhaarLast4,
      "emergencyContactName" to emergencyContactName,
      "emergencyContactPhone" to emergencyContactPhone,
      "licenceNo" to licenceNo.ifBlank { "PENDING" },
      "licenceClass" to licenceClass,
      "licenceExpiry" to licenceExpiry,
      "joiningDate" to joiningDate,
      "payType" to payType,
      "payRatePaise" to payRatePaise.coerceAtLeast(0L),
      "battaPerDayPaise" to battaPerDayPaise.coerceAtLeast(0L),
      "openingAdvancePaise" to openingAdvancePaise.coerceAtLeast(0L),
      "bankUpi" to bankUpi,
      "assignedTruckId" to assignedTruckId,
      "status" to status,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Customer(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val company: String = "",
  val customerType: String = "Trader",
  val mobile: String = "",
  val altContact: String = "",
  val email: String = "",
  val address: String = "",
  val city: String = "",
  val state: String = "",
  val gstin: String = "",
  val pan: String = "",
  val creditDays: Long = 30L,
  val creditLimitPaise: Long = 0L,
  val openingBalancePaise: Long = 0L,
  val openingBalanceOwedByCustomer: Boolean = true,
  val defaultRateNotes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "company" to company,
      "customerType" to customerType,
      "mobile" to mobile,
      "altContact" to altContact,
      "email" to email,
      "address" to address,
      "city" to city,
      "state" to state,
      "gstin" to gstin,
      "pan" to pan,
      "creditDays" to creditDays.coerceAtLeast(0L),
      "creditLimitPaise" to creditLimitPaise.coerceAtLeast(0L),
      "openingBalancePaise" to openingBalancePaise.coerceAtLeast(0L),
      "openingBalanceOwedByCustomer" to openingBalanceOwedByCustomer,
      "defaultRateNotes" to defaultRateNotes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Supplier(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val category: String = "FUEL_PUMP",
  val mobile: String = "",
  val city: String = "",
  val gstin: String = "",
  val creditDays: Long = 15L,
  val openingBalancePaise: Long = 0L,
  val bankUpi: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "category" to category,
      "mobile" to mobile,
      "city" to city,
      "gstin" to gstin,
      "creditDays" to creditDays.coerceAtLeast(0L),
      "openingBalancePaise" to openingBalancePaise.coerceAtLeast(0L),
      "bankUpi" to bankUpi,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Booking(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val customerId: String = "",
  val fromPlace: String = "",
  val toPlace: String = "",
  val material: String = "",
  val weightMt: Double = 0.0,
  val truckType: String = "Open body",
  val pickupDate: String = "",
  val quotedFreightPaise: Long = 0L,
  val status: String = "ENQUIRY",
  val convertedTripId: String = "",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "customerId" to customerId,
      "fromPlace" to fromPlace,
      "toPlace" to toPlace,
      "material" to material,
      "weightMt" to weightMt.coerceAtLeast(0.0),
      "truckType" to truckType,
      "pickupDate" to pickupDate,
      "quotedFreightPaise" to quotedFreightPaise.coerceAtLeast(0L),
      "status" to status,
      "convertedTripId" to convertedTripId,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class TripStop(
  val seq: Long = 1L,
  val place: String = "",
  val dropQty: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class Trip(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val tripNo: String = "",
  val bookingId: String = "",
  val customerId: String = "",
  val truckId: String = "",
  val driverId: String = "",
  val helperName: String = "",
  val fromPlace: String = "",
  val toPlace: String = "",
  val stops: List<TripStop> = emptyList(),
  val distanceKm: Long = 0L,
  val startDate: String = "",
  val expectedDeliveryDate: String = "",
  val deliveredAtMillis: Long = 0L,
  val closedAtMillis: Long = 0L,
  val startOdometer: Long = 0L,
  val endOdometer: Long = 0L,
  val material: String = "Tiles",
  val weightMt: Double = 0.0,
  val packages: Long = 0L,
  val loadingPoint: String = "",
  val unloadingPoint: String = "",
  val consignorName: String = "",
  val consignorPhone: String = "",
  val consigneeName: String = "",
  val consigneePhone: String = "",
  val ewayBillNo: String = "",
  val goodsValuePaise: Long = 0L,
  val loadingPhotoUri: String = "",
  val freightType: String = "FIXED",
  val freightRatePaise: Long = 0L,
  val freightQty: Double = 1.0,
  val freightAmountPaise: Long = 0L,
  val loadingChargePaise: Long = 0L,
  val unloadingChargePaise: Long = 0L,
  val detentionChargePaise: Long = 0L,
  val otherChargePaise: Long = 0L,
  val commissionType: String = "FIXED",
  val commissionValue: Double = 0.0,
  val agentId: String = "",
  val agentName: String = "",
  val customerAdvancePaise: Long = 0L,
  val driverCashGivenPaise: Long = 0L,
  val driverBattaPerDayPaise: Long = 0L,
  val tdsPercent: Double = 0.0,
  val shortageQty: Double = 0.0,
  val shortagePaise: Long = 0L,
  val damageQty: Double = 0.0,
  val damagePaise: Long = 0L,
  val detentionDays: Long = 0L,
  val podUri: String = "",
  val receiverName: String = "",
  val receiverPhone: String = "",
  val closingRemarks: String = "",
  val status: String = "RUNNING",
  val currentStage: String = "IN_TRANSIT",
  val delayed: Boolean = false,
  val parentTripId: String = "",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val stopsList = stops.take(15).map {
      mapOf("seq" to it.seq, "place" to it.place, "dropQty" to it.dropQty)
    }
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "tripNo" to tripNo,
      "bookingId" to bookingId,
      "customerId" to customerId,
      "truckId" to truckId,
      "driverId" to driverId,
      "helperName" to helperName,
      "fromPlace" to fromPlace,
      "toPlace" to toPlace,
      "stops" to stopsList,
      "distanceKm" to distanceKm.coerceAtLeast(0L),
      "startDate" to startDate,
      "expectedDeliveryDate" to expectedDeliveryDate,
      "deliveredAtMillis" to deliveredAtMillis.coerceAtLeast(0L),
      "closedAtMillis" to closedAtMillis.coerceAtLeast(0L),
      "startOdometer" to startOdometer.coerceAtLeast(0L),
      "endOdometer" to endOdometer.coerceAtLeast(0L),
      "material" to material,
      "weightMt" to weightMt.coerceAtLeast(0.0),
      "packages" to packages.coerceAtLeast(0L),
      "loadingPoint" to loadingPoint,
      "unloadingPoint" to unloadingPoint,
      "consignorName" to consignorName,
      "consignorPhone" to consignorPhone,
      "consigneeName" to consigneeName,
      "consigneePhone" to consigneePhone,
      "ewayBillNo" to ewayBillNo,
      "goodsValuePaise" to goodsValuePaise.coerceAtLeast(0L),
      "loadingPhotoUri" to loadingPhotoUri,
      "freightType" to freightType,
      "freightRatePaise" to freightRatePaise.coerceAtLeast(0L),
      "freightQty" to freightQty.coerceAtLeast(0.0),
      "freightAmountPaise" to freightAmountPaise.coerceAtLeast(0L),
      "loadingChargePaise" to loadingChargePaise.coerceAtLeast(0L),
      "unloadingChargePaise" to unloadingChargePaise.coerceAtLeast(0L),
      "detentionChargePaise" to detentionChargePaise.coerceAtLeast(0L),
      "otherChargePaise" to otherChargePaise.coerceAtLeast(0L),
      "commissionType" to commissionType,
      "commissionValue" to commissionValue.coerceAtLeast(0.0),
      "agentId" to agentId,
      "agentName" to agentName,
      "customerAdvancePaise" to customerAdvancePaise.coerceAtLeast(0L),
      "driverCashGivenPaise" to driverCashGivenPaise.coerceAtLeast(0L),
      "driverBattaPerDayPaise" to driverBattaPerDayPaise.coerceAtLeast(0L),
      "tdsPercent" to tdsPercent.coerceAtLeast(0.0),
      "shortageQty" to shortageQty.coerceAtLeast(0.0),
      "shortagePaise" to shortagePaise.coerceAtLeast(0L),
      "damageQty" to damageQty.coerceAtLeast(0.0),
      "damagePaise" to damagePaise.coerceAtLeast(0L),
      "detentionDays" to detentionDays.coerceAtLeast(0L),
      "podUri" to podUri,
      "receiverName" to receiverName,
      "receiverPhone" to receiverPhone,
      "closingRemarks" to closingRemarks,
      "status" to status,
      "currentStage" to currentStage,
      "delayed" to delayed,
      "parentTripId" to parentTripId,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class FuelEntry(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val truckId: String = "",
  val tripId: String = "",
  val driverId: String = "",
  val supplierId: String = "",
  val fuelDate: String = "",
  val litres: Double = 0.0,
  val ratePaise: Long = 0L,
  val amountPaise: Long = 0L,
  val odometer: Long = 0L,
  val fullTank: Boolean = true,
  val paymentMode: String = "Cash",
  val paidBy: String = "Owner",
  val slipUri: String = "",
  val approvalStatus: String = "APPROVED",
  val rejectionReason: String = "",
  val mileageCalc: Double = 0.0,
  val enteredByRole: String = "OWNER",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "truckId" to truckId,
      "tripId" to tripId,
      "driverId" to driverId,
      "supplierId" to supplierId,
      "fuelDate" to fuelDate,
      "litres" to litres.coerceAtLeast(0.0),
      "ratePaise" to ratePaise.coerceAtLeast(0L),
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "odometer" to odometer.coerceAtLeast(0L),
      "fullTank" to fullTank,
      "paymentMode" to paymentMode,
      "paidBy" to paidBy,
      "slipUri" to slipUri,
      "approvalStatus" to approvalStatus,
      "rejectionReason" to rejectionReason,
      "mileageCalc" to mileageCalc.coerceAtLeast(0.0),
      "enteredByRole" to enteredByRole,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Expense(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val scope: String = "TRIP",
  val category: String = "Toll / FASTag",
  val truckId: String = "",
  val tripId: String = "",
  val driverId: String = "",
  val supplierId: String = "",
  val expDate: String = "",
  val amountPaise: Long = 0L,
  val paymentMode: String = "Cash",
  val paidBy: String = "Owner",
  val billUri: String = "",
  val source: String = "MANUAL",
  val sourceRefId: String = "",
  val fastagTxnId: String = "",
  val approvalStatus: String = "APPROVED",
  val rejectionReason: String = "",
  val enteredByRole: String = "OWNER",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "scope" to scope,
      "category" to category,
      "truckId" to truckId,
      "tripId" to tripId,
      "driverId" to driverId,
      "supplierId" to supplierId,
      "expDate" to expDate,
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "paymentMode" to paymentMode,
      "paidBy" to paidBy,
      "billUri" to billUri,
      "source" to source,
      "sourceRefId" to sourceRefId,
      "fastagTxnId" to fastagTxnId,
      "approvalStatus" to approvalStatus,
      "rejectionReason" to rejectionReason,
      "enteredByRole" to enteredByRole,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class MaintenanceRecord(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val truckId: String = "",
  val serviceType: String = "Regular service",
  val serviceDate: String = "",
  val odometer: Long = 0L,
  val supplierId: String = "",
  val partsSummary: String = "",
  val partsAmountPaise: Long = 0L,
  val labourAmountPaise: Long = 0L,
  val totalAmountPaise: Long = 0L,
  val paymentStatus: String = "Paid",
  val billUri: String = "",
  val nextDueKm: Long = 0L,
  val nextDueDate: String = "",
  val inWorkshop: Boolean = false,
  val workshopFrom: String = "",
  val workshopTo: String = "",
  val expenseId: String = "",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "truckId" to truckId,
      "serviceType" to serviceType,
      "serviceDate" to serviceDate,
      "odometer" to odometer.coerceAtLeast(0L),
      "supplierId" to supplierId,
      "partsSummary" to partsSummary,
      "partsAmountPaise" to partsAmountPaise.coerceAtLeast(0L),
      "labourAmountPaise" to labourAmountPaise.coerceAtLeast(0L),
      "totalAmountPaise" to totalAmountPaise.coerceAtLeast(0L),
      "paymentStatus" to paymentStatus,
      "billUri" to billUri,
      "nextDueKm" to nextDueKm.coerceAtLeast(0L),
      "nextDueDate" to nextDueDate,
      "inWorkshop" to inWorkshop,
      "workshopFrom" to workshopFrom,
      "workshopTo" to workshopTo,
      "expenseId" to expenseId,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class TyreRecord(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val truckId: String = "",
  val serialNo: String = "",
  val brand: String = "MRF",
  val size: String = "295/80R22.5",
  val conditionType: String = "New",
  val position: String = "Front-Left",
  val fittedDate: String = "",
  val fittedOdometer: Long = 0L,
  val costPaise: Long = 0L,
  val retreadCount: Long = 0L,
  val supplierId: String = "",
  val status: String = "RUNNING",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "truckId" to truckId,
      "serialNo" to serialNo,
      "brand" to brand,
      "size" to size,
      "conditionType" to conditionType,
      "position" to position,
      "fittedDate" to fittedDate,
      "fittedOdometer" to fittedOdometer.coerceAtLeast(0L),
      "costPaise" to costPaise.coerceAtLeast(0L),
      "retreadCount" to retreadCount.coerceAtLeast(0L),
      "supplierId" to supplierId,
      "status" to status,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class ServiceSchedule(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val truckId: String = "",
  val item: String = "Engine Oil",
  val intervalKm: Long = 15000L,
  val intervalDays: Long = 180L,
  val lastDoneKm: Long = 0L,
  val lastDoneDate: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "truckId" to truckId,
      "item" to item,
      "intervalKm" to intervalKm.coerceAtLeast(0L),
      "intervalDays" to intervalDays.coerceAtLeast(0L),
      "lastDoneKm" to lastDoneKm.coerceAtLeast(0L),
      "lastDoneDate" to lastDoneDate,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class PaymentAllocation(
  val targetType: String = "TRIP",
  val targetId: String = "",
  val amountPaise: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class Payment(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val direction: String = "IN",
  val partyType: String = "CUSTOMER",
  val partyId: String = "",
  val amountPaise: Long = 0L,
  val payDate: String = "",
  val mode: String = "UPI",
  val reference: String = "",
  val accountId: String = "",
  val tdsPaise: Long = 0L,
  val otherDeductionPaise: Long = 0L,
  val deductionReason: String = "",
  val chequeStatus: String = "CLEARED",
  val bounceChargePaise: Long = 0L,
  val allocations: List<PaymentAllocation> = emptyList(),
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val allocList = allocations.take(30).map {
      mapOf(
        "targetType" to it.targetType,
        "targetId" to it.targetId,
        "amountPaise" to it.amountPaise
      )
    }
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "direction" to direction,
      "partyType" to partyType,
      "partyId" to partyId,
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "payDate" to payDate,
      "mode" to mode,
      "reference" to reference,
      "accountId" to accountId,
      "tdsPaise" to tdsPaise.coerceAtLeast(0L),
      "otherDeductionPaise" to otherDeductionPaise.coerceAtLeast(0L),
      "deductionReason" to deductionReason,
      "chequeStatus" to chequeStatus,
      "bounceChargePaise" to bounceChargePaise.coerceAtLeast(0L),
      "allocations" to allocList,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Invoice(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val invoiceNo: String = "",
  val customerId: String = "",
  val invoiceDate: String = "",
  val dueDate: String = "",
  val tripIds: List<String> = emptyList(),
  val subtotalPaise: Long = 0L,
  val gstPercent: Long = 0L,
  val gstAmountPaise: Long = 0L,
  val totalPaise: Long = 0L,
  val rcm: Boolean = false,
  val terms: String = "Payment due within 30 days.",
  val status: String = "UNPAID",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "invoiceNo" to invoiceNo,
      "customerId" to customerId,
      "invoiceDate" to invoiceDate,
      "dueDate" to dueDate,
      "tripIds" to tripIds.take(30),
      "subtotalPaise" to subtotalPaise.coerceAtLeast(0L),
      "gstPercent" to gstPercent.coerceAtLeast(0L),
      "gstAmountPaise" to gstAmountPaise.coerceAtLeast(0L),
      "totalPaise" to totalPaise.coerceAtLeast(0L),
      "rcm" to rcm,
      "terms" to terms,
      "status" to status,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Bilty(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val tripId: String = "",
  val lrNo: String = "",
  val lrDate: String = "",
  val freightTerms: String = "To be billed",
  val gstPayer: String = "Consignee (RCM)",
  val insuranceDetails: String = "Owner's Risk",
  val consignorName: String = "",
  val consigneeName: String = "",
  val fromPlace: String = "",
  val toPlace: String = "",
  val material: String = "",
  val weightMt: Double = 0.0,
  val packages: Long = 0L,
  val freightAmountPaise: Long = 0L,
  val trackingToken: String = "",
  val remarks: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "tripId" to tripId,
      "lrNo" to lrNo,
      "lrDate" to lrDate,
      "freightTerms" to freightTerms,
      "gstPayer" to gstPayer,
      "insuranceDetails" to insuranceDetails,
      "consignorName" to consignorName,
      "consigneeName" to consigneeName,
      "fromPlace" to fromPlace,
      "toPlace" to toPlace,
      "material" to material,
      "weightMt" to weightMt.coerceAtLeast(0.0),
      "packages" to packages.coerceAtLeast(0L),
      "freightAmountPaise" to freightAmountPaise.coerceAtLeast(0L),
      "trackingToken" to trackingToken,
      "remarks" to remarks,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class DriverLedgerEntry(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val driverId: String = "",
  val entryDate: String = "",
  val entryType: String = "ADVANCE",
  val amountPaise: Long = 0L,
  val tripId: String = "",
  val paymentId: String = "",
  val recoveryPlan: String = "From salary",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "driverId" to driverId,
      "entryDate" to entryDate,
      "entryType" to entryType,
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "tripId" to tripId,
      "paymentId" to paymentId,
      "recoveryPlan" to recoveryPlan,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class AttendanceRecord(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val personType: String = "DRIVER",
  val personId: String = "",
  val attDate: String = "",
  val status: String = "PRESENT",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "personType" to personType,
      "personId" to personId,
      "attDate" to attDate,
      "status" to status,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class SalaryRecord(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val personType: String = "DRIVER",
  val personId: String = "",
  val monthKey: String = "",
  val grossPaise: Long = 0L,
  val battaPaise: Long = 0L,
  val bonusPaise: Long = 0L,
  val deductionsPaise: Long = 0L,
  val advanceRecoveryPaise: Long = 0L,
  val netPayablePaise: Long = 0L,
  val paidAmountPaise: Long = 0L,
  val status: String = "UNPAID",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "personType" to personType,
      "personId" to personId,
      "monthKey" to monthKey,
      "grossPaise" to grossPaise.coerceAtLeast(0L),
      "battaPaise" to battaPaise.coerceAtLeast(0L),
      "bonusPaise" to bonusPaise.coerceAtLeast(0L),
      "deductionsPaise" to deductionsPaise.coerceAtLeast(0L),
      "advanceRecoveryPaise" to advanceRecoveryPaise.coerceAtLeast(0L),
      "netPayablePaise" to netPayablePaise,
      "paidAmountPaise" to paidAmountPaise.coerceAtLeast(0L),
      "status" to status,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class BankAccount(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "Cash in Hand",
  val accountType: String = "CASH",
  val bankName: String = "",
  val openingBalancePaise: Long = 0L,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "accountType" to accountType,
      "bankName" to bankName,
      "openingBalancePaise" to openingBalancePaise,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class AccountEntry(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val accountId: String = "",
  val entryDate: String = "",
  val direction: String = "IN",
  val amountPaise: Long = 0L,
  val category: String = "",
  val partyName: String = "",
  val sourceType: String = "MANUAL",
  val sourceId: String = "",
  val transfer: Boolean = false,
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "accountId" to accountId,
      "entryDate" to entryDate,
      "direction" to direction,
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "category" to category,
      "partyName" to partyName,
      "sourceType" to sourceType,
      "sourceId" to sourceId,
      "transfer" to transfer,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class ComplianceDocument(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val ownerType: String = "TRUCK",
  val ownerRefId: String = "",
  val docType: String = "Insurance",
  val docNo: String = "",
  val issueDate: String = "",
  val expiryDate: String = "",
  val fileUri: String = "",
  val version: Long = 1L,
  val renewalCostPaise: Long = 0L,
  val reminderDays: String = "30,15,7,1",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "ownerType" to ownerType,
      "ownerRefId" to ownerRefId,
      "docType" to docType,
      "docNo" to docNo,
      "issueDate" to issueDate,
      "expiryDate" to expiryDate,
      "fileUri" to fileUri,
      "version" to version.coerceAtLeast(1L),
      "renewalCostPaise" to renewalCostPaise.coerceAtLeast(0L),
      "reminderDays" to reminderDays,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class Challan(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val truckId: String = "",
  val driverId: String = "",
  val challanNo: String = "",
  val challanDate: String = "",
  val amountPaise: Long = 0L,
  val status: String = "PENDING",
  val borneBy: String = "OWNER",
  val notes: String = "",
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "truckId" to truckId,
      "driverId" to driverId,
      "challanNo" to challanNo,
      "challanDate" to challanDate,
      "amountPaise" to amountPaise.coerceAtLeast(0L),
      "status" to status,
      "borneBy" to borneBy,
      "notes" to notes,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class StaffMember(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val name: String = "",
  val mobile: String = "",
  val email: String = "",
  val role: String = "MANAGER",
  val permissionsJson: String = "",
  val truckAccessJson: String = "ALL",
  val active: Boolean = true,
  val archived: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "name" to name,
      "mobile" to mobile,
      "email" to email,
      "role" to role,
      "permissionsJson" to permissionsJson,
      "truckAccessJson" to truckAccessJson,
      "active" to active,
      "archived" to archived,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class AuditLog(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val actorUid: String = "",
  val actorName: String = "",
  val entity: String = "",
  val entityId: String = "",
  val action: String = "",
  val summary: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "actorUid" to actorUid,
      "actorName" to actorName,
      "entity" to entity,
      "entityId" to entityId,
      "action" to action,
      "summary" to summary,
      "createdAt" to FieldValue.serverTimestamp(),
      "updatedAt" to FieldValue.serverTimestamp()
    )
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
  @DocumentId val id: String = "",
  val ownerUid: String = "",
  val memberUids: List<String> = emptyList(),
  val notifType: String = "SYSTEM",
  val title: String = "",
  val body: String = "",
  val refType: String = "",
  val refId: String = "",
  val read: Boolean = false,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null
) {
  fun toWriteMap(isCreate: Boolean): Map<String, Any> {
    val map = mutableMapOf<String, Any?>(
      "ownerUid" to ownerUid,
      "memberUids" to memberUids,
      "notifType" to notifType,
      "title" to title,
      "body" to body,
      "refType" to refType,
      "refId" to refId,
      "read" to read,
      "updatedAt" to FieldValue.serverTimestamp()
    )
    if (isCreate) map["createdAt"] = FieldValue.serverTimestamp()
    @Suppress("UNCHECKED_CAST")
    return map.filterValues { it != null } as Map<String, Any>
  }
}
