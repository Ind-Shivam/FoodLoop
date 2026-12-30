package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.FoodCategory
import com.example.data.model.FoodListing
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FoodListingCard
import com.example.ui.components.MiniBrandLogo

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(
    currentUserId: String,
    userDisplayName: String,
    profileState: UiState<UserProfile?>,
    availableListingsState: UiState<List<FoodListing>>,
    isBusy: Boolean,
    onOpenAddListing: () -> Unit,
    onOpenProfile: () -> Unit,
    onRequestFood: (listingId: String, requesterName: String, note: String, onDone: () -> Unit) -> Unit,
    onMarkCollected: (listingId: String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<FoodCategory?>(null) }
    var requestTarget by remember { mutableStateOf<FoodListing?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    val needsRegistration = profileState is UiState.Success && profile == null

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        MiniBrandLogo()
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = if (profile != null) {
                                    "${profile.safeRole.label} · ${profile.effectiveDisplayName}"
                                } else {
                                    "Welcome, ${userDisplayName.ifBlank { "Friend" }}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier.testTag("open_profile_button")
                    ) {
                        Surface(
                            modifier = Modifier.size(38.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Person,
                                    contentDescription = stringResource(R.string.cd_profile),
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Donor/Receiver Registration prompt banner
            if (needsRegistration) {
                item(key = "registration_prompt") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(
                                    text = "Complete your registration",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = "Register as a Restaurant, Mess, Household, or NGO to speed up food pickups.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            TextButton(
                                onClick = onOpenProfile,
                                modifier = Modifier.testTag("complete_registration_button")
                            ) {
                                Text(
                                    text = "Register",
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Search Field
            item(key = "search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search meals, locations, or donors…") },
                    leadingIcon = {
                        Icon(Icons.Outlined.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_clear_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("browse_search_input")
                )
            }

            // Category Filter Chips
            item(key = "categories") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("filter_category_all")
                    )
                    FoodCategory.entries.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = {
                                selectedCategory = if (selectedCategory == category) null else category
                            },
                            label = { Text(category.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("filter_category_${category.name.lowercase()}")
                        )
                    }
                }
            }

            // Feed Content
            when (availableListingsState) {
                is UiState.Loading -> {
                    item(key = "loading") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }

                is UiState.Error -> {
                    item(key = "error") {
                        EmptyStateCard(
                            icon = Icons.Outlined.Close,
                            title = "Could not load available food",
                            subtitle = availableListingsState.message
                        )
                    }
                }

                is UiState.Success -> {
                    val query = searchQuery.trim().lowercase()
                    val filtered = availableListingsState.data.filter { item ->
                        val matchesCategory = selectedCategory == null || item.safeCategory == selectedCategory
                        val matchesQuery = query.isEmpty() ||
                            item.title.lowercase().contains(query) ||
                            item.location.lowercase().contains(query) ||
                            item.donorName.lowercase().contains(query) ||
                            item.description.lowercase().contains(query)
                        matchesCategory && matchesQuery
                    }

                    item(key = "feed_count") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Available nearby (${filtered.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "${filtered.sumOf { it.servingsInt }} servings ready",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (filtered.isEmpty()) {
                        item(key = "empty") {
                            EmptyStateCard(
                                icon = Icons.Outlined.VolunteerActivism,
                                title = if (availableListingsState.data.isEmpty()) {
                                    "No surplus food listed yet"
                                } else {
                                    "No matching food listings"
                                },
                                subtitle = if (availableListingsState.data.isEmpty()) {
                                    "Be the first restaurant, mess, or household to share edible surplus meals with local NGOs."
                                } else {
                                    "Try clearing your search or choosing another food category."
                                },
                                actionLabel = if (availableListingsState.data.isEmpty()) "List surplus food" else "Clear filters",
                                onAction = {
                                    if (availableListingsState.data.isEmpty()) {
                                        onOpenAddListing()
                                    } else {
                                        searchQuery = ""
                                        selectedCategory = null
                                    }
                                }
                            )
                        }
                    } else {
                        items(filtered, key = { it.id }) { listing ->
                            val isOwnListing = listing.donorId == currentUserId
                            FoodListingCard(listing = listing) {
                                Spacer(modifier = Modifier.height(6.dp))
                                if (isOwnListing) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Your listing · Waiting for request",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedButton(
                                            onClick = { onMarkCollected(listing.id) },
                                            enabled = !isBusy,
                                            modifier = Modifier.testTag("walkin_collect_${listing.id}")
                                        ) {
                                            Icon(
                                                Icons.Outlined.CheckCircle,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.size(6.dp))
                                            Text("Collected")
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { requestTarget = listing },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("request_food_button_${listing.id}")
                                    ) {
                                        Icon(
                                            Icons.Outlined.VolunteerActivism,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("Request this food")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Request Food Bottom Sheet
    val activeTarget = requestTarget
    if (activeTarget != null) {
        val defaultReceiver = profile?.effectiveDisplayName ?: userDisplayName.ifBlank { "" }
        RequestFoodSheet(
            listing = activeTarget,
            defaultReceiverName = defaultReceiver,
            isBusy = isBusy,
            onDismiss = { requestTarget = null },
            onConfirm = { receiverName, note ->
                onRequestFood(activeTarget.id, receiverName, note) {
                    requestTarget = null
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestFoodSheet(
    listing: FoodListing,
    defaultReceiverName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (receiverName: String, note: String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var receiverName by remember(listing.id) { mutableStateOf(defaultReceiverName) }
    var pickupNote by remember(listing.id) { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Request surplus food",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = listing.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${listing.quantityLabel} (${listing.servingsInt} servings) · ${listing.location}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Pickup window: ${listing.availabilityWindow}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            OutlinedTextField(
                value = receiverName,
                onValueChange = { receiverName = it; validationError = null },
                label = { Text("NGO / Receiver name") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_receiver_name_input")
            )

            OutlinedTextField(
                value = pickupNote,
                onValueChange = { pickupNote = it; validationError = null },
                label = { Text("Pickup note & ETA (optional)") },
                placeholder = { Text("e.g., Volunteer arriving by bike in 25 mins") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("request_note_input")
            )

            if (validationError != null) {
                Text(
                    text = validationError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        when {
                            receiverName.trim().isEmpty() ->
                                validationError = "Please enter your NGO or receiver name."
                            receiverName.trim().length > 100 ->
                                validationError = "Name must be 100 characters or fewer."
                            pickupNote.trim().length > 300 ->
                                validationError = "Note must be 300 characters or fewer."
                            else -> onConfirm(receiverName.trim(), pickupNote.trim())
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("confirm_request_food_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Confirm request")
                    }
                }
            }
        }
    }
}
