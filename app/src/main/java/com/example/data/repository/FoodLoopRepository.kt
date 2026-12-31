package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BOOTSTRAPPED_ADMIN_EMAILS
import com.example.data.model.DietaryType
import com.example.data.model.FoodCategory
import com.example.data.model.FoodListing
import com.example.data.model.ListingStatus
import com.example.data.model.OrgType
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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

class FoodLoopRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")
    }

    private fun matchingAdminEmail(user: com.google.firebase.auth.FirebaseUser): String? {
        val candidates = buildList {
            user.email?.let { add(it) }
            user.providerData.forEach { info ->
                info.email?.let { add(it) }
            }
        }.map { it.trim().lowercase() }
        return candidates.firstOrNull { it in BOOTSTRAPPED_ADMIN_EMAILS }
    }

    private fun isBootstrappedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && matchingAdminEmail(user) != null
    }

    suspend fun checkIsAdmin(uid: String): Boolean {
        if (uid.isBlank()) return false
        if (isBootstrappedAdmin()) return true
        val user = auth.currentUser
        if (user != null && matchingAdminEmail(user) != null && !user.isEmailVerified) {
            try {
                user.reload().await()
                if (isBootstrappedAdmin()) return true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Fall through to Firestore admins marker lookup
            }
        }
        return try {
            val doc = db.collection(COLLECTION_ADMINS).document(uid).get().await()
            doc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    fun observeMyProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "$COLLECTION_USERS/$userId"
        emitAll(
            db.collection(COLLECTION_USERS).document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeAvailableListings(activeUserId: String): Flow<List<FoodListing>> = flow {
        val path = COLLECTION_LISTINGS
        emitAll(
            db.collection(COLLECTION_LISTINGS)
                .whereEqualTo("status", ListingStatus.AVAILABLE.name)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, activeUserId)
                    throw error
                }
        )
    }

    fun observeMyDonations(userId: String): Flow<List<FoodListing>> = flow {
        val path = COLLECTION_LISTINGS
        emitAll(
            db.collection(COLLECTION_LISTINGS)
                .whereEqualTo("donorId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyRequests(userId: String): Flow<List<FoodListing>> = flow {
        val path = COLLECTION_LISTINGS
        emitAll(
            db.collection(COLLECTION_LISTINGS)
                .whereEqualTo("requestedByUid", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeAllListingsAdmin(activeUserId: String): Flow<List<FoodListing>> = flow {
        val path = COLLECTION_LISTINGS
        emitAll(
            db.collection(COLLECTION_LISTINGS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        FoodListing::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, activeUserId)
                    throw error
                }
        )
    }

    fun observeAllUsersAdmin(activeUserId: String): Flow<List<UserProfile>> = flow {
        val path = COLLECTION_USERS
        emitAll(
            db.collection(COLLECTION_USERS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, OperationType.LIST, path, activeUserId)
                    throw error
                }
        )
    }

    suspend fun saveUserProfile(
        existingProfile: UserProfile?,
        displayName: String,
        organizationName: String,
        role: UserRole,
        orgType: OrgType,
        phone: String,
        city: String,
        address: String
    ): Result<Unit> {
        val cleanName = displayName.trim()
        val cleanOrg = organizationName.trim()
        val cleanPhone = phone.trim()
        val cleanCity = city.trim()
        val cleanAddress = address.trim()

        if (cleanName.isEmpty() || cleanName.length > 80) {
            return Result.failure(IllegalArgumentException("Name must be 1 to 80 characters."))
        }
        if (cleanOrg.length > 100) {
            return Result.failure(IllegalArgumentException("Organization name must be under 100 characters."))
        }
        if (cleanPhone.length > 30) {
            return Result.failure(IllegalArgumentException("Phone number must be under 30 characters."))
        }
        if (cleanCity.length > 80) {
            return Result.failure(IllegalArgumentException("City must be under 80 characters."))
        }
        if (cleanAddress.length > 200) {
            return Result.failure(IllegalArgumentException("Address must be under 200 characters."))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(COLLECTION_USERS).document(uid)

        return try {
            val existingSnap = if (existingProfile == null) docRef.get().await() else null
            val alreadyExists = existingProfile != null || existingSnap?.exists() == true

            if (alreadyExists) {
                val updatePayload = buildMap<String, Any> {
                    put("displayName", cleanName)
                    put("organizationName", cleanOrg)
                    put("role", role.name)
                    put("donorType", orgType.name)
                    put("phone", cleanPhone)
                    put("city", cleanCity)
                    put("address", cleanAddress)
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.update(updatePayload).await()
            } else {
                val createPayload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", cleanName)
                    if (cleanOrg.isNotEmpty()) put("organizationName", cleanOrg)
                    put("role", role.name)
                    put("donorType", orgType.name)
                    if (cleanPhone.isNotEmpty()) put("phone", cleanPhone)
                    if (cleanCity.isNotEmpty()) put("city", cleanCity)
                    if (cleanAddress.isNotEmpty()) put("address", cleanAddress)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingProfile == null) OperationType.CREATE else OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createFoodListing(
        donorName: String,
        donorType: OrgType,
        title: String,
        description: String,
        category: FoodCategory,
        quantityLabel: String,
        servings: Int,
        location: String,
        availabilityWindow: String,
        dietaryType: DietaryType
    ): Result<Unit> {
        val safeDonorType = if (donorType.isDonorEligible) donorType else OrgType.HOUSEHOLD
        val validationError = validateListingInputs(
            donorName, title, description, quantityLabel, servings, location, availabilityWindow
        )
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(COLLECTION_LISTINGS).document()

        return try {
            val payload = buildMap<String, Any> {
                put("donorId", uid)
                put("donorName", donorName.trim())
                put("donorType", safeDonorType.name)
                put("title", title.trim())
                if (description.trim().isNotEmpty()) put("description", description.trim())
                put("category", category.name)
                put("quantityLabel", quantityLabel.trim())
                put("servings", servings.toLong())
                put("location", location.trim())
                put("availabilityWindow", availabilityWindow.trim())
                put("dietaryType", dietaryType.name)
                put("status", ListingStatus.AVAILABLE.name)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateFoodListingDetails(
        listingId: String,
        donorName: String,
        donorType: OrgType,
        title: String,
        description: String,
        category: FoodCategory,
        quantityLabel: String,
        servings: Int,
        location: String,
        availabilityWindow: String,
        dietaryType: DietaryType
    ): Result<Unit> {
        val safeDonorType = if (donorType.isDonorEligible) donorType else OrgType.HOUSEHOLD
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Missing listing ID."))
        val validationError = validateListingInputs(
            donorName, title, description, quantityLabel, servings, location, availabilityWindow
        )
        if (validationError != null) return Result.failure(IllegalArgumentException(validationError))

        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)
        return try {
            requireUserId()
            val payload = mapOf<String, Any>(
                "donorName" to donorName.trim(),
                "donorType" to safeDonorType.name,
                "title" to title.trim(),
                "description" to description.trim(),
                "category" to category.name,
                "quantityLabel" to quantityLabel.trim(),
                "servings" to servings.toLong(),
                "location" to location.trim(),
                "availabilityWindow" to availabilityWindow.trim(),
                "dietaryType" to dietaryType.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun requestFoodListing(
        listingId: String,
        requesterName: String,
        note: String
    ): Result<Unit> {
        val cleanName = requesterName.trim()
        val cleanNote = note.trim()
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Invalid listing."))
        if (cleanName.isEmpty() || cleanName.length > 100) {
            return Result.failure(IllegalArgumentException("Receiver / NGO name must be 1 to 100 characters."))
        }
        if (cleanNote.length > 300) {
            return Result.failure(IllegalArgumentException("Pickup note must be under 300 characters."))
        }

        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)

        return try {
            val payload = buildMap<String, Any> {
                put("status", ListingStatus.REQUESTED.name)
                put("requestedByUid", uid)
                put("requestedByName", cleanName)
                if (cleanNote.isNotEmpty()) put("requestNote", cleanNote)
                put("requestedAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun releaseFoodRequest(listingId: String): Result<Unit> {
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Invalid listing."))
        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)
        return try {
            requireUserId()
            val payload = mapOf<String, Any>(
                "status" to ListingStatus.AVAILABLE.name,
                "requestedByUid" to FieldValue.delete(),
                "requestedByName" to FieldValue.delete(),
                "requestNote" to FieldValue.delete(),
                "requestedAt" to FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun markListingCollected(listingId: String): Result<Unit> {
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Invalid listing."))
        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)
        return try {
            requireUserId()
            val payload = mapOf<String, Any>(
                "status" to ListingStatus.COLLECTED.name,
                "collectedAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun adminResetListingToAvailable(listingId: String): Result<Unit> {
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Invalid listing."))
        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)
        return try {
            requireUserId()
            val payload = mapOf<String, Any>(
                "status" to ListingStatus.AVAILABLE.name,
                "requestedByUid" to FieldValue.delete(),
                "requestedByName" to FieldValue.delete(),
                "requestNote" to FieldValue.delete(),
                "requestedAt" to FieldValue.delete(),
                "collectedAt" to FieldValue.delete(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteFoodListing(listingId: String): Result<Unit> {
        if (listingId.isBlank()) return Result.failure(IllegalArgumentException("Invalid listing."))
        val docRef = db.collection(COLLECTION_LISTINGS).document(listingId)
        return try {
            requireUserId()
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    private fun validateListingInputs(
        donorName: String,
        title: String,
        description: String,
        quantityLabel: String,
        servings: Int,
        location: String,
        availabilityWindow: String
    ): String? {
        if (donorName.trim().isEmpty() || donorName.trim().length > 100) {
            return "Donor / kitchen name must be 1 to 100 characters."
        }
        if (title.trim().length < 2 || title.trim().length > 100) {
            return "Food name must be 2 to 100 characters."
        }
        if (description.trim().length > 400) {
            return "Description must be under 400 characters."
        }
        if (quantityLabel.trim().isEmpty() || quantityLabel.trim().length > 50) {
            return "Quantity label must be 1 to 50 characters."
        }
        if (servings !in 1..10000) {
            return "Estimated servings must be between 1 and 10,000."
        }
        if (location.trim().length < 2 || location.trim().length > 200) {
            return "Pickup location must be 2 to 200 characters."
        }
        if (availabilityWindow.trim().length < 2 || availabilityWindow.trim().length > 100) {
            return "Availability window must be 2 to 100 characters."
        }
        return null
    }

    private fun logStreamErrorIfActive(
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

    companion object {
        const val COLLECTION_USERS = "users"
        const val COLLECTION_LISTINGS = "food_listings"
        const val COLLECTION_ADMINS = "admins"
    }
}
