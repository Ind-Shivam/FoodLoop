package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DietaryType
import com.example.data.model.FoodCategory
import com.example.data.model.FoodListing
import com.example.data.model.ImpactStats
import com.example.data.model.ListingStatus
import com.example.data.model.OrgType
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.FoodLoopRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppMessage {
    data class Success(val text: String) : AppMessage
    data class Error(val text: String) : AppMessage
}

@OptIn(ExperimentalCoroutinesApi::class)
class FoodLoopViewModel(
    private val repository: FoodLoopRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _messages = MutableSharedFlow<AppMessage>(extraBufferCapacity = 1)
    val messages: SharedFlow<AppMessage> = _messages.asSharedFlow()

    init {
        refreshAdminStatus()
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin(currentUserId)
        }
    }

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeMyProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { emit(unwrapStreamError(it, "profile")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val availableListings: StateFlow<UiState<List<FoodListing>>> =
        repository.observeAvailableListings(currentUserId)
            .map<List<FoodListing>, UiState<List<FoodListing>>> { UiState.Success(it) }
            .catch { emit(unwrapStreamError(it, "available listings")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myDonations: StateFlow<UiState<List<FoodListing>>> =
        repository.observeMyDonations(currentUserId)
            .map<List<FoodListing>, UiState<List<FoodListing>>> { UiState.Success(it) }
            .catch { emit(unwrapStreamError(it, "my donations")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val myRequests: StateFlow<UiState<List<FoodListing>>> =
        repository.observeMyRequests(currentUserId)
            .map<List<FoodListing>, UiState<List<FoodListing>>> { UiState.Success(it) }
            .catch { emit(unwrapStreamError(it, "my requests")) }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val adminAllListings: StateFlow<UiState<List<FoodListing>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllListingsAdmin(currentUserId)
                .map<List<FoodListing>, UiState<List<FoodListing>>> { UiState.Success(it) }
                .catch { emit(unwrapStreamError(it, "all listings")) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val adminAllUsers: StateFlow<UiState<List<UserProfile>>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(UiState.Success(emptyList()))
            else repository.observeAllUsersAdmin(currentUserId)
                .map<List<UserProfile>, UiState<List<UserProfile>>> { UiState.Success(it) }
                .catch { emit(unwrapStreamError(it, "registered users")) }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val impactStats: StateFlow<ImpactStats> = combine(
        _isAdmin,
        availableListings,
        myDonations,
        myRequests,
        adminAllListings,
        adminAllUsers
    ) { values ->
        val admin = values[0] as Boolean
        val avail = (values[1] as? UiState.Success<List<FoodListing>>)?.data.orEmpty()
        val donated = (values[2] as? UiState.Success<List<FoodListing>>)?.data.orEmpty()
        val requested = (values[3] as? UiState.Success<List<FoodListing>>)?.data.orEmpty()
        val allAdmin = (values[4] as? UiState.Success<List<FoodListing>>)?.data.orEmpty()
        val usersAdmin = (values[5] as? UiState.Success<List<UserProfile>>)?.data.orEmpty()

        val sourceListings = if (admin) {
            allAdmin
        } else {
            (avail + donated + requested).associateBy { it.id }.values.toList()
        }

        val availableList = sourceListings.filter { it.safeStatus == ListingStatus.AVAILABLE }
        val requestedList = sourceListings.filter { it.safeStatus == ListingStatus.REQUESTED }
        val collectedList = sourceListings.filter { it.safeStatus == ListingStatus.COLLECTED }

        ImpactStats(
            totalListings = sourceListings.size,
            availableCount = availableList.size,
            requestedCount = requestedList.size,
            collectedCount = collectedList.size,
            servingsRescued = collectedList.sumOf { it.servingsInt },
            activeServingsAvailable = availableList.sumOf { it.servingsInt },
            registeredUsersCount = if (admin) usersAdmin.size else 0,
            donorsCount = if (admin) usersAdmin.count { it.safeRole == UserRole.DONOR || it.safeRole == UserRole.BOTH } else 0,
            receiversCount = if (admin) usersAdmin.count { it.safeRole == UserRole.RECEIVER || it.safeRole == UserRole.BOTH } else 0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = ImpactStats()
    )

    fun saveProfile(
        existing: UserProfile?,
        displayName: String,
        organizationName: String,
        role: UserRole,
        orgType: OrgType,
        phone: String,
        city: String,
        address: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.saveUserProfile(
                existingProfile = existing,
                displayName = displayName,
                organizationName = organizationName,
                role = role,
                orgType = orgType,
                phone = phone,
                city = city,
                address = address
            )
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Profile saved to FoodLoop"))
                onComplete()
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Failed to save profile"))
            }
        }
    }

    fun submitFoodListing(
        editingListingId: String?,
        donorName: String,
        donorType: OrgType,
        title: String,
        description: String,
        category: FoodCategory,
        quantityLabel: String,
        servings: Int,
        location: String,
        availabilityWindow: String,
        dietaryType: DietaryType,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = if (editingListingId.isNullOrBlank()) {
                repository.createFoodListing(
                    donorName = donorName,
                    donorType = donorType,
                    title = title,
                    description = description,
                    category = category,
                    quantityLabel = quantityLabel,
                    servings = servings,
                    location = location,
                    availabilityWindow = availabilityWindow,
                    dietaryType = dietaryType
                )
            } else {
                repository.updateFoodListingDetails(
                    listingId = editingListingId,
                    donorName = donorName,
                    donorType = donorType,
                    title = title,
                    description = description,
                    category = category,
                    quantityLabel = quantityLabel,
                    servings = servings,
                    location = location,
                    availabilityWindow = availabilityWindow,
                    dietaryType = dietaryType
                )
            }
            _isActionBusy.value = false
            result.onSuccess {
                val msg = if (editingListingId.isNullOrBlank()) "Surplus food listing published" else "Listing updated"
                _messages.tryEmit(AppMessage.Success(msg))
                onComplete()
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not save listing"))
            }
        }
    }

    fun requestFood(
        listingId: String,
        requesterName: String,
        note: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.requestFoodListing(listingId, requesterName, note)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Food requested! Coordinate pickup with the donor."))
                onComplete()
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not request listing"))
            }
        }
    }

    fun releaseRequest(listingId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.releaseFoodRequest(listingId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Listing returned to Available"))
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not release request"))
            }
        }
    }

    fun markCollected(listingId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.markListingCollected(listingId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Marked as Collected! Meal rescued."))
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not update status"))
            }
        }
    }

    fun adminReopenListing(listingId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.adminResetListingToAvailable(listingId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Admin: Listing reopened as Available"))
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not reopen listing"))
            }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.deleteFoodListing(listingId)
            _isActionBusy.value = false
            result.onSuccess {
                _messages.tryEmit(AppMessage.Success("Listing deleted"))
            }.onFailure { err ->
                _messages.tryEmit(AppMessage.Error(err.localizedMessage ?: "Could not delete listing"))
            }
        }
    }

    private fun unwrapStreamError(error: Throwable, label: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.localizedMessage ?: "Unable to load $label.")
    }

    private companion object {
        const val TAG = "FoodLoopVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
