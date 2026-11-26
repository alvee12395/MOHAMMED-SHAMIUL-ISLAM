package com.example.data

import android.content.Context
import com.example.R
import com.example.model.BangladeshDirectory
import com.example.model.BedReport
import com.example.model.BloodDonor
import com.example.model.BloodGroup
import com.example.model.BloodRequest
import com.example.model.Hospital
import com.example.model.HospitalType
import com.example.model.OxygenSupplyStatus
import com.example.model.RequestStatus
import com.example.model.RequestUrgency
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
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

class RoktoShebaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        check(!uid.isNullOrBlank()) {
            "User must be signed in with Google before accessing Firestore."
        }
        return uid
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val safeName = (user.displayName?.takeIf { it.isNotBlank() } ?: "RoktoSheba Member").take(80)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to (user.email ?: "").take(160),
                    "preferredDivision" to "Dhaka",
                    "preferredArea" to "Shahbagh",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null && (it !is String || it.isNotEmpty()) }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedInitialBangladeshHospitalsIfEmpty(): Result<Unit> {
        val path = "hospitals"
        return try {
            val uid = requireUserId()
            val existing = db.collection("hospitals")
                .whereEqualTo("country", "BD")
                .limit(1)
                .get()
                .await()
            if (existing.isEmpty) {
                val batch = db.batch()
                BangladeshDirectory.initialHospitals.forEach { template ->
                    val docRef = db.collection("hospitals").document(template.docId)
                    val payload = mapOf(
                        "submittedByUid" to uid,
                        "name" to template.name,
                        "hospitalType" to template.hospitalType.name,
                        "division" to template.division,
                        "district" to template.district,
                        "area" to template.area,
                        "address" to template.address,
                        "hotline" to template.hotline,
                        "latitude" to template.latitude,
                        "longitude" to template.longitude,
                        "icuAvailable" to template.icuAvailable,
                        "icuTotal" to template.icuTotal,
                        "ccuAvailable" to template.ccuAvailable,
                        "ccuTotal" to template.ccuTotal,
                        "generalAvailable" to template.generalAvailable,
                        "generalTotal" to template.generalTotal,
                        "cabinAvailable" to template.cabinAvailable,
                        "cabinTotal" to template.cabinTotal,
                        "oxygenSupply" to template.oxygenSupply.name,
                        "country" to "BD",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) return@flow
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    handleStreamError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    suspend fun updatePreferredArea(userId: String, division: String, area: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Cannot modify another user's profile." }
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredDivision" to division.trim().take(40),
                    "preferredArea" to area.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeAvailableDonors(): Flow<List<BloodDonor>> = flow {
        val uid = requireUserId()
        val path = "blood_donors"
        emitAll(
            db.collection("blood_donors")
                .whereEqualTo("country", "BD")
                .whereEqualTo("available", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyDonorProfile(userId: String): Flow<BloodDonor?> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) return@flow
        val path = "blood_donors"
        emitAll(
            db.collection("blood_donors")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).firstOrNull()
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun upsertMyDonorProfile(
        donorName: String,
        bloodGroup: BloodGroup,
        division: String,
        district: String,
        area: String,
        contactPhone: String,
        latitude: Double,
        longitude: Double,
        available: Boolean,
        lastDonatedMonthsAgo: Long,
        donationCount: Long,
        note: String?
    ): Result<Unit> {
        var docPath = "blood_donors/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val trimmedName = donorName.trim()
            val trimmedPhone = contactPhone.trim()
            require(trimmedName.length in 2..80) { "Donor name must be 2 to 80 characters." }
            require(trimmedPhone.length in 6..24) { "Enter a valid Bangladeshi phone number." }
            require(lastDonatedMonthsAgo in 0L..120L) { "Months since last donation must be 0-120." }
            require(donationCount in 0L..500L) { "Donation count must be 0-500." }

            val docRef = db.collection("blood_donors").document(uid)
            docPath = docRef.path
            val existingSnap = docRef.get().await()
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(200)

            if (existingSnap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "donorName" to trimmedName,
                    "bloodGroup" to bloodGroup.label,
                    "division" to division.trim().take(40),
                    "district" to district.trim().take(40),
                    "area" to area.trim().take(60),
                    "contactPhone" to trimmedPhone,
                    "latitude" to latitude.coerceIn(20.0, 27.0),
                    "longitude" to longitude.coerceIn(88.0, 93.0),
                    "available" to available,
                    "lastDonatedMonthsAgo" to lastDonatedMonthsAgo,
                    "donationCount" to donationCount,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) {
                    updates["note"] = cleanNote
                } else if (existingSnap.contains("note")) {
                    updates["note"] = FieldValue.delete()
                }
                docRef.update(updates).await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "donorName" to trimmedName,
                    "bloodGroup" to bloodGroup.label,
                    "division" to division.trim().take(40),
                    "district" to district.trim().take(40),
                    "area" to area.trim().take(60),
                    "contactPhone" to trimmedPhone,
                    "latitude" to latitude.coerceIn(20.0, 27.0),
                    "longitude" to longitude.coerceIn(88.0, 93.0),
                    "available" to available,
                    "lastDonatedMonthsAgo" to lastDonatedMonthsAgo,
                    "donationCount" to donationCount,
                    "country" to "BD",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) {
                    payload["note"] = cleanNote
                }
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleDonorAvailability(available: Boolean): Result<Unit> {
        var docPath = "blood_donors/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("blood_donors").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "available" to available,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMyDonorProfile(): Result<Unit> {
        var docPath = "blood_donors/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("blood_donors").document(uid)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeHospitals(): Flow<List<Hospital>> = flow {
        val uid = requireUserId()
        val path = "hospitals"
        emitAll(
            db.collection("hospitals")
                .whereEqualTo("country", "BD")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Hospital::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeRecentBedReports(): Flow<List<BedReport>> = flow {
        val uid = requireUserId()
        val path = "bed_reports"
        emitAll(
            db.collection("bed_reports")
                .whereEqualTo("country", "BD")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BedReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun submitBedReportAndUpdateHospital(
        hospital: Hospital,
        icuAvailable: Long,
        ccuAvailable: Long,
        generalAvailable: Long,
        cabinAvailable: Long,
        oxygenSupply: OxygenSupplyStatus,
        note: String?
    ): Result<Unit> {
        val path = "hospitals/${hospital.id}"
        return try {
            val uid = requireUserId()
            require(hospital.id.isNotBlank()) { "Hospital ID cannot be blank." }
            require(icuAvailable in 0L..hospital.icuTotal) { "Available ICU beds must be between 0 and ${hospital.icuTotal}." }
            require(ccuAvailable in 0L..hospital.ccuTotal) { "Available CCU beds must be between 0 and ${hospital.ccuTotal}." }
            require(generalAvailable in 0L..hospital.generalTotal) { "Available General beds must be between 0 and ${hospital.generalTotal}." }
            require(cabinAvailable in 0L..hospital.cabinTotal) { "Available Cabins must be between 0 and ${hospital.cabinTotal}." }

            val hospitalRef = db.collection("hospitals").document(hospital.id)
            val reportRef = db.collection("bed_reports").document()
            val reporterName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Community Reporter").take(80)
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(240)

            val reportPayload = mutableMapOf<String, Any>(
                "userId" to uid,
                "hospitalId" to hospital.id,
                "hospitalName" to hospital.name,
                "reporterName" to reporterName,
                "icuAvailable" to icuAvailable,
                "ccuAvailable" to ccuAvailable,
                "generalAvailable" to generalAvailable,
                "cabinAvailable" to cabinAvailable,
                "country" to "BD",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote != null) {
                reportPayload["note"] = cleanNote
            }

            val batch = db.batch()
            batch.update(
                hospitalRef,
                mapOf(
                    "icuAvailable" to icuAvailable,
                    "ccuAvailable" to ccuAvailable,
                    "generalAvailable" to generalAvailable,
                    "cabinAvailable" to cabinAvailable,
                    "oxygenSupply" to oxygenSupply.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(reportRef, reportPayload)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addHospital(
        name: String,
        hospitalType: HospitalType,
        division: String,
        district: String,
        area: String,
        address: String,
        hotline: String,
        latitude: Double,
        longitude: Double,
        icuAvailable: Long,
        icuTotal: Long,
        ccuAvailable: Long,
        ccuTotal: Long,
        generalAvailable: Long,
        generalTotal: Long,
        cabinAvailable: Long,
        cabinTotal: Long,
        oxygenSupply: OxygenSupplyStatus
    ): Result<Unit> {
        var path = "hospitals"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            val trimmedAddress = address.trim()
            val trimmedHotline = hotline.trim()
            require(trimmedName.length in 3..120) { "Hospital name must be 3 to 120 characters." }
            require(trimmedAddress.length in 4..160) { "Address must be 4 to 160 characters." }
            require(trimmedHotline.length in 4..30) { "Hotline must be 4 to 30 characters." }
            require(icuTotal in 0L..500L && icuAvailable in 0L..icuTotal) { "Invalid ICU bed count." }
            require(ccuTotal in 0L..500L && ccuAvailable in 0L..ccuTotal) { "Invalid CCU bed count." }
            require(generalTotal in 0L..5000L && generalAvailable in 0L..generalTotal) { "Invalid General bed count." }
            require(cabinTotal in 0L..1000L && cabinAvailable in 0L..cabinTotal) { "Invalid Cabin count." }

            val docRef = db.collection("hospitals").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "submittedByUid" to uid,
                    "name" to trimmedName,
                    "hospitalType" to hospitalType.name,
                    "division" to division.trim().take(40),
                    "district" to district.trim().take(40),
                    "area" to area.trim().take(60),
                    "address" to trimmedAddress,
                    "hotline" to trimmedHotline,
                    "latitude" to latitude.coerceIn(20.0, 27.0),
                    "longitude" to longitude.coerceIn(88.0, 93.0),
                    "icuAvailable" to icuAvailable,
                    "icuTotal" to icuTotal,
                    "ccuAvailable" to ccuAvailable,
                    "ccuTotal" to ccuTotal,
                    "generalAvailable" to generalAvailable,
                    "generalTotal" to generalTotal,
                    "cabinAvailable" to cabinAvailable,
                    "cabinTotal" to cabinTotal,
                    "oxygenSupply" to oxygenSupply.name,
                    "country" to "BD",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeOpenBloodRequests(): Flow<List<BloodRequest>> = flow {
        val uid = requireUserId()
        val path = "blood_requests"
        emitAll(
            db.collection("blood_requests")
                .whereEqualTo("status", RequestStatus.OPEN.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMyBloodRequests(userId: String): Flow<List<BloodRequest>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) return@flow
        val path = "blood_requests"
        emitAll(
            db.collection("blood_requests")
                .whereEqualTo("userId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun createBloodRequest(
        patientLabel: String,
        bloodGroup: BloodGroup,
        bagsNeeded: Long,
        hospitalName: String,
        division: String,
        area: String,
        urgency: RequestUrgency,
        contactPhone: String,
        note: String?
    ): Result<Unit> {
        var docPath = "blood_requests"
        return try {
            val uid = requireUserId()
            val trimmedPatient = patientLabel.trim()
            val trimmedHospital = hospitalName.trim()
            val trimmedPhone = contactPhone.trim()
            require(trimmedPatient.length in 2..80) { "Case label must be 2 to 80 characters." }
            require(trimmedHospital.length in 3..120) { "Hospital name must be 3 to 120 characters." }
            require(trimmedPhone.length in 6..24) { "Enter a valid contact phone number." }
            require(bagsNeeded in 1L..10L) { "Bags needed must be between 1 and 10." }

            val docRef = db.collection("blood_requests").document()
            docPath = docRef.path
            val cleanNote = note?.trim()?.takeIf { it.isNotEmpty() }?.take(240)
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "patientLabel" to trimmedPatient,
                "bloodGroup" to bloodGroup.label,
                "bagsNeeded" to bagsNeeded,
                "hospitalName" to trimmedHospital,
                "division" to division.trim().take(40),
                "area" to area.trim().take(60),
                "urgency" to urgency.name,
                "contactPhone" to trimmedPhone,
                "status" to RequestStatus.OPEN.name,
                "country" to "BD",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote != null) {
                payload["note"] = cleanNote
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markBloodRequestFulfilled(requestId: String): Result<Unit> {
        val docPath = "blood_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Request ID must not be blank." }
            db.collection("blood_requests").document(requestId).update(
                mapOf(
                    "status" to RequestStatus.FULFILLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBloodRequest(requestId: String): Result<Unit> {
        val docPath = "blood_requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Request ID must not be blank." }
            db.collection("blood_requests").document(requestId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }
}
