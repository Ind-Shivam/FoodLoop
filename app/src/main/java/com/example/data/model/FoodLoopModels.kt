package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val BOOTSTRAPPED_ADMIN_EMAILS: Set<String> = setOf(
    "ssshindedharashiv@gmail.com",
    "vishwasshinde558@gmail.com"
)

enum class UserRole(val label: String, val subtitle: String) {
    DONOR("Food Donor", "List surplus meals from your kitchen or event"),
    RECEIVER("NGO / Receiver", "Browse and claim surplus food for people in need"),
    BOTH("Donor & Receiver", "Both share surplus food and coordinate pickups")
}

enum class OrgType(val label: String, val isDonorEligible: Boolean) {
    RESTAURANT("Restaurant", true),
    MESS("Hostel / Mess", true),
    HOUSEHOLD("Household", true),
    CATERER("Caterer / Event", true),
    NGO("Registered NGO", false),
    COMMUNITY("Community Kitchen", false),
    NONE("Individual", false)
}

enum class FoodCategory(val label: String) {
    COOKED_MEALS("Cooked Meals"),
    BAKERY("Bakery"),
    PRODUCE("Fresh Produce"),
    PACKAGED("Packaged"),
    DAIRY_DRINKS("Dairy & Drinks")
}

enum class DietaryType(val label: String) {
    VEG("Veg"),
    VEGAN("Vegan"),
    NON_VEG("Non-Veg"),
    MIXED("Mixed")
}

enum class ListingStatus(val label: String) {
    AVAILABLE("Available"),
    REQUESTED("Requested"),
    COLLECTED("Collected")
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val organizationName: String = "",
    val role: String = UserRole.BOTH.name,
    val donorType: String = OrgType.HOUSEHOLD.name,
    val phone: String = "",
    val city: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeRole: UserRole
        get() = UserRole.entries.firstOrNull { it.name == role } ?: UserRole.BOTH

    val safeOrgType: OrgType
        get() = OrgType.entries.firstOrNull { it.name == donorType } ?: OrgType.HOUSEHOLD

    val effectiveDisplayName: String
        get() = organizationName.ifBlank { displayName }.ifBlank { "Community Member" }
}

@Keep
@IgnoreExtraProperties
data class FoodListing(
    @DocumentId val id: String = "",
    val donorId: String = "",
    val donorName: String = "",
    val donorType: String = OrgType.RESTAURANT.name,
    val title: String = "",
    val description: String = "",
    val category: String = FoodCategory.COOKED_MEALS.name,
    val quantityLabel: String = "",
    val servings: Long = 1L,
    val location: String = "",
    val availabilityWindow: String = "",
    val dietaryType: String = DietaryType.VEG.name,
    val status: String = ListingStatus.AVAILABLE.name,
    val requestedByUid: String = "",
    val requestedByName: String = "",
    val requestNote: String = "",
    @ServerTimestamp val requestedAt: Timestamp? = null,
    @ServerTimestamp val collectedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val safeDonorType: OrgType
        get() = OrgType.entries.firstOrNull { it.name == donorType } ?: OrgType.RESTAURANT

    val safeCategory: FoodCategory
        get() = FoodCategory.entries.firstOrNull { it.name == category } ?: FoodCategory.COOKED_MEALS

    val safeDietaryType: DietaryType
        get() = DietaryType.entries.firstOrNull { it.name == dietaryType } ?: DietaryType.VEG

    val safeStatus: ListingStatus
        get() = ListingStatus.entries.firstOrNull { it.name == status } ?: ListingStatus.AVAILABLE

    val servingsInt: Int
        get() = servings.toInt().coerceAtLeast(1)
}

data class ImpactStats(
    val totalListings: Int = 0,
    val availableCount: Int = 0,
    val requestedCount: Int = 0,
    val collectedCount: Int = 0,
    val servingsRescued: Int = 0,
    val activeServingsAvailable: Int = 0,
    val registeredUsersCount: Int = 0,
    val donorsCount: Int = 0,
    val receiversCount: Int = 0
) {
    /** Approximate CO2e avoided: ~2.5 kg CO2e per 1 kg food (~0.45 kg per meal serving) = ~1.1 kg CO2e/serving. */
    val co2SavedKg: Int
        get() = (servingsRescued * 1.1).toInt()

    /** Approximate food weight rescued in kg (~0.45 kg per average meal serving). */
    val foodWeightRescuedKg: Int
        get() = (servingsRescued * 0.45).toInt()

    val completionRatePercent: Int
        get() = if (totalListings == 0) 0 else ((collectedCount.toFloat() / totalListings) * 100).toInt()
}

data class SdgConnection(
    val number: Int,
    val title: String,
    val targetCode: String,
    val headline: String,
    val howFoodLoopConnects: String,
    val actionChecklist: List<String>
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
