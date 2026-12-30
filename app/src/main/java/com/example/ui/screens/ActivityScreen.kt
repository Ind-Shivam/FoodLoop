package com.example.ui.screens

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FoodListing
import com.example.data.model.ListingStatus
import com.example.data.model.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.FoodListingCard

@Composable
fun ActivityScreen(
    myDonationsState: UiState<List<FoodListing>>,
    myRequestsState: UiState<List<FoodListing>>,
    isBusy: Boolean,
    onAddListing: () -> Unit,
    onEditListing: (FoodListing) -> Unit,
    onDeleteListing: (String) -> Unit,
    onReleaseRequest: (String) -> Unit,
    onMarkCollected: (String) -> Unit,
    onBrowseFood: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var deleteConfirmTarget by remember { mutableStateOf<FoodListing?>(null) }

    val donatedCount = (myDonationsState as? UiState.Success)?.data?.size ?: 0
    val requestedCount = (myRequestsState as? UiState.Success)?.data?.size ?: 0

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "title") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Collection Activity",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Track every handoff from Available to Requested to Collected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "segmented_tabs") {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SegmentedButton(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        modifier = Modifier.testTag("activity_tab_donations")
                    ) {
                        Text("My Donations ($donatedCount)")
                    }
                    SegmentedButton(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        modifier = Modifier.testTag("activity_tab_requests")
                    ) {
                        Text("My Requests ($requestedCount)")
                    }
                }
            }

            val activeState = if (selectedTab == 0) myDonationsState else myRequestsState
            when (activeState) {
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
                            icon = Icons.Outlined.Inventory2,
                            title = "Unable to load activity",
                            subtitle = activeState.message
                        )
                    }
                }

                is UiState.Success -> {
                    if (activeState.data.isEmpty()) {
                        item(key = "empty") {
                            if (selectedTab == 0) {
                                EmptyStateCard(
                                    icon = Icons.Outlined.Inventory2,
                                    title = "No donated food yet",
                                    subtitle = "List surplus meals from your restaurant, mess, event, or home kitchen.",
                                    actionLabel = "Add food listing",
                                    onAction = onAddListing
                                )
                            } else {
                                EmptyStateCard(
                                    icon = Icons.Outlined.VolunteerActivism,
                                    title = "No active requests yet",
                                    subtitle = "Browse available food nearby and request items for pickup.",
                                    actionLabel = "Browse food",
                                    onAction = onBrowseFood
                                )
                            }
                        }
                    } else {
                        items(activeState.data, key = { it.id }) { listing ->
                            FoodListingCard(
                                listing = listing,
                                showThumbnail = false
                            ) {
                                Spacer(modifier = Modifier.height(6.dp))
                                if (listing.requestNote.isNotBlank() && listing.safeStatus != ListingStatus.AVAILABLE) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = MaterialTheme.shapes.small,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "Pickup note: ${listing.requestNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                }

                                if (selectedTab == 0) {
                                    // Donor actions
                                    when (listing.safeStatus) {
                                        ListingStatus.AVAILABLE -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onMarkCollected(listing.id) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Collected")
                                                }
                                                IconButton(
                                                    onClick = { onEditListing(listing) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.testTag("edit_listing_${listing.id}")
                                                ) {
                                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit listing")
                                                }
                                                IconButton(
                                                    onClick = { deleteConfirmTarget = listing },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.testTag("delete_listing_${listing.id}")
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Delete,
                                                        contentDescription = "Delete listing",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }

                                        ListingStatus.REQUESTED -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onReleaseRequest(listing.id) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Outlined.Undo, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Release")
                                                }
                                                Button(
                                                    onClick = { onMarkCollected(listing.id) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("mark_collected_${listing.id}")
                                                ) {
                                                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Mark Collected")
                                                }
                                            }
                                        }

                                        ListingStatus.COLLECTED -> {
                                            Text(
                                                text = "Thank you — ${listing.servingsInt} servings successfully rescued.",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                } else {
                                    // Receiver actions
                                    when (listing.safeStatus) {
                                        ListingStatus.REQUESTED -> {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                OutlinedButton(
                                                    onClick = { onReleaseRequest(listing.id) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(Icons.Outlined.Undo, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Cancel")
                                                }
                                                Button(
                                                    onClick = { onMarkCollected(listing.id) },
                                                    enabled = !isBusy,
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("confirm_collected_${listing.id}")
                                                ) {
                                                    Icon(Icons.Outlined.CheckCircle, null, Modifier.size(16.dp))
                                                    Spacer(Modifier.size(6.dp))
                                                    Text("Picked Up")
                                                }
                                            }
                                        }

                                        ListingStatus.COLLECTED -> {
                                            Text(
                                                text = "Collected — ${listing.servingsInt} servings received.",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }

                                        ListingStatus.AVAILABLE -> Unit
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val confirmTarget = deleteConfirmTarget
    if (confirmTarget != null) {
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            title = { Text("Delete food listing?") },
            text = { Text("Remove \"${confirmTarget.title}\" from FoodLoop? This cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteListing(confirmTarget.id)
                        deleteConfirmTarget = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
