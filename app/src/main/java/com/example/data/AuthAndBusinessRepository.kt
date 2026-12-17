package com.example.data

import android.content.Context
import com.example.R
import com.example.domain.IndianFormatting
import com.example.model.AuditLog
import com.example.model.BankAccount
import com.example.model.Business
import com.example.model.StaffMember
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MemoryCacheSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

object FirestoreProvider {
  fun getDatabase(context: Context): FirebaseFirestore {
    val dbId = context.applicationContext.getString(R.string.firestore_database_id)
    val db = FirebaseFirestore.getInstance(dbId)
    runCatching {
      db.firestoreSettings = firestoreSettings {
        setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
      }
    }
    return db
  }

  fun getDatabase(databaseId: String): FirebaseFirestore {
    val db = FirebaseFirestore.getInstance(databaseId)
    runCatching {
      db.firestoreSettings = firestoreSettings {
        setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
      }
    }
    return db
  }
}

class AuthAndBusinessRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth
) {
  constructor(context: Context) : this(FirestoreProvider.getDatabase(context))

  fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
    if (userId.isBlank()) {
      emit(null)
      return@flow
    }
    val docRef = db.collection("users").document(userId)
    emitAll(
      docRef.snapshots()
        .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        }
    )
  }

  fun observeBusinesses(userId: String): Flow<List<Business>> = flow {
    if (userId.isBlank()) {
      emit(emptyList())
      return@flow
    }
    val path = "businesses"
    emitAll(
      db.collection(path)
        .whereArrayContains("memberUids", userId)
        .snapshots()
        .map { snap ->
          snap.toObjects(Business::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            .filter { !it.archived }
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

  suspend fun ensureUserProfile(
    userId: String,
    displayName: String,
    email: String?,
    defaultLanguage: String
  ): Result<Unit> {
    val docPath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId) { "Signed-in user changed." }
      val docRef = db.collection("users").document(uid)
      val snap = docRef.get().await()
      if (!snap.exists()) {
        val profile = UserProfile(
          uid = uid,
          name = displayName.ifBlank { "Fleet Owner" },
          email = email,
          language = defaultLanguage,
          activeMode = "OWNER"
        )
        docRef.set(profile.toWriteMap(isCreate = true)).await()
      } else {
        val updates = mutableMapOf<String, Any>(
          "updatedAt" to FieldValue.serverTimestamp()
        )
        if (displayName.isNotBlank() && snap.getString("name").isNullOrBlank()) {
          updates["name"] = displayName
        }
        if (!email.isNullOrBlank() && snap.getString("email").isNullOrBlank()) {
          updates["email"] = email
        }
        docRef.update(updates).await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updateUserPreferences(
    userId: String,
    language: String? = null,
    activeBusinessId: String? = null,
    pinCode: String? = null,
    largeText: Boolean? = null,
    activeMode: String? = null,
    name: String? = null,
    mobile: String? = null
  ): Result<Unit> {
    val docPath = "users/$userId"
    return try {
      val uid = requireUserId()
      check(uid == userId)
      val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
      if (language != null) updates["language"] = language
      if (activeBusinessId != null) updates["activeBusinessId"] = activeBusinessId
      if (pinCode != null) updates["pinCode"] = pinCode
      if (largeText != null) updates["largeText"] = largeText
      if (activeMode != null) updates["activeMode"] = activeMode
      if (!name.isNullOrBlank()) updates["name"] = name
      if (mobile != null) updates["mobile"] = mobile
      db.document(docPath).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  suspend fun createBusinessWithDefaults(
    ownerName: String,
    businessName: String,
    city: String,
    state: String,
    businessType: String,
    gstin: String,
    pan: String,
    address: String,
    biltyPrefix: String,
    fyStartMonth: Long
  ): Result<String> {
    var path = "businesses"
    return try {
      val uid = requireUserId()
      require(businessName.trim().length >= 2) { "Business name must be at least 2 characters." }
      val bizRef = db.collection("businesses").document()
      path = bizRef.path
      val bizId = bizRef.id
      val members = listOf(uid)

      val business = Business(
        ownerUid = uid,
        memberUids = members,
        name = businessName.trim(),
        businessType = businessType.ifBlank { "Fleet owner" },
        city = city.trim(),
        state = state.ifBlank { "Gujarat" },
        gstin = gstin.uppercase().trim(),
        pan = pan.uppercase().trim(),
        address = address.trim(),
        biltyPrefix = biltyPrefix.uppercase().trim().ifBlank { "TK" },
        nextLrNumber = 101L,
        fyStartMonth = fyStartMonth.coerceIn(1L, 12L)
      )

      val cashAccRef = bizRef.collection("accounts").document()
      val bankAccRef = bizRef.collection("accounts").document()
      val staffOwnerRef = bizRef.collection("staff").document()
      val auditRef = bizRef.collection("audit_logs").document()
      val userRef = db.collection("users").document(uid)

      val batch = db.batch()
      batch.set(bizRef, business.toWriteMap(isCreate = true))
      batch.set(
        cashAccRef,
        BankAccount(
          ownerUid = uid,
          memberUids = members,
          name = "Cash in Hand",
          accountType = "CASH",
          openingBalancePaise = 0L
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        bankAccRef,
        BankAccount(
          ownerUid = uid,
          memberUids = members,
          name = "Business Bank Account",
          accountType = "BANK",
          bankName = "Primary Bank",
          openingBalancePaise = 0L
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        staffOwnerRef,
        StaffMember(
          ownerUid = uid,
          memberUids = members,
          name = ownerName.ifBlank { "Owner" },
          mobile = "9999999999",
          role = "OWNER",
          active = true
        ).toWriteMap(isCreate = true)
      )
      batch.set(
        auditRef,
        AuditLog(
          ownerUid = uid,
          memberUids = members,
          actorUid = uid,
          actorName = ownerName.ifBlank { "Owner" },
          entity = "BUSINESS",
          entityId = bizId,
          action = "CREATE",
          summary = "Created business ${business.name}"
        ).toWriteMap()
      )
      batch.update(
        userRef,
        mapOf(
          "activeBusinessId" to bizId,
          "name" to ownerName.ifBlank { "Fleet Owner" },
          "updatedAt" to FieldValue.serverTimestamp()
        )
      )
      batch.commit().await()
      Result.success(bizId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateBusiness(business: Business): Result<Unit> {
    val path = "businesses/${business.id}"
    return try {
      requireUserId()
      require(business.id.isNotBlank())
      val updates = mapOf(
        "name" to business.name.trim(),
        "businessType" to business.businessType,
        "city" to business.city.trim(),
        "state" to business.state,
        "gstin" to business.gstin.uppercase().trim(),
        "pan" to business.pan.uppercase().trim(),
        "address" to business.address.trim(),
        "biltyPrefix" to business.biltyPrefix.uppercase().trim().ifBlank { "TK" },
        "fyStartMonth" to business.fyStartMonth.coerceIn(1L, 12L),
        "commissionAsDeduction" to business.commissionAsDeduction,
        "hideFreightFromDriver" to business.hideFreightFromDriver,
        "updatedAt" to FieldValue.serverTimestamp()
      )
      db.document(path).update(updates).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }
}
