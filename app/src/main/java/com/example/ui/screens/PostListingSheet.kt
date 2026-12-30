package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.DietaryType
import com.example.data.model.FoodCategory
import com.example.data.model.FoodListing
import com.example.data.model.OrgType
import com.example.data.model.UserProfile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostListingSheet(
    editingListing: FoodListing?,
    profile: UserProfile?,
    fallbackUserName: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        editingId: String?,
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
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val donorTypes = remember { OrgType.entries.filter { it.isDonorEligible } }

    var title by remember(editingListing) { mutableStateOf(editingListing?.title ?: "") }
    var description by remember(editingListing) { mutableStateOf(editingListing?.description ?: "") }
    var quantityLabel by remember(editingListing) { mutableStateOf(editingListing?.quantityLabel ?: "") }
    var servingsText by remember(editingListing) {
        mutableStateOf(editingListing?.servingsInt?.toString() ?: "15")
    }
    var location by remember(editingListing) {
        mutableStateOf(editingListing?.location ?: profile?.address?.ifBlank { profile.city } ?: "")
    }
    var availabilityWindow by remember(editingListing) {
        mutableStateOf(editingListing?.availabilityWindow ?: "Today, next 3 hours")
    }
    var donorName by remember(editingListing) {
        mutableStateOf(
            editingListing?.donorName
                ?: profile?.effectiveDisplayName
                ?: fallbackUserName.ifBlank { "" }
        )
    }
    var donorType by remember(editingListing) {
        mutableStateOf(
            editingListing?.safeDonorType
                ?: profile?.safeOrgType?.takeIf { it.isDonorEligible }
                ?: OrgType.RESTAURANT
        )
    }
    var category by remember(editingListing) {
        mutableStateOf(editingListing?.safeCategory ?: FoodCategory.COOKED_MEALS)
    }
    var dietaryType by remember(editingListing) {
        mutableStateOf(editingListing?.safeDietaryType ?: DietaryType.VEG)
    }
    var errorText by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (editingListing == null) "Add surplus food" else "Edit food listing",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it; errorText = null },
                label = { Text("Food name *") },
                placeholder = { Text("e.g., Fresh Veg Pulao & Dal") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_title_input")
            )

            Text(
                text = "Category",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FoodCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = category == cat,
                        onClick = { category = cat },
                        label = { Text(cat.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quantityLabel,
                    onValueChange = { quantityLabel = it; errorText = null },
                    label = { Text("Quantity *") },
                    placeholder = { Text("20 boxes / 6 kg") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("listing_quantity_input")
                )
                OutlinedTextField(
                    value = servingsText,
                    onValueChange = { input ->
                        servingsText = input.filter { it.isDigit() }.take(5)
                        errorText = null
                    },
                    label = { Text("Servings *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.9f)
                        .testTag("listing_servings_input")
                )
            }

            Text(
                text = "Dietary type",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DietaryType.entries.forEach { dt ->
                    FilterChip(
                        selected = dietaryType == dt,
                        onClick = { dietaryType = dt },
                        label = { Text(dt.label) }
                    )
                }
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it; errorText = null },
                label = { Text("Pickup location *") },
                placeholder = { Text("Landmark, street, or gate number") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_location_input")
            )

            OutlinedTextField(
                value = availabilityWindow,
                onValueChange = { availabilityWindow = it; errorText = null },
                label = { Text("Availability window *") },
                placeholder = { Text("e.g., Today, 6:30 PM – 9:30 PM") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_availability_input")
            )

            OutlinedTextField(
                value = donorName,
                onValueChange = { donorName = it; errorText = null },
                label = { Text("Donor / Kitchen name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_donor_name_input")
            )

            Text(
                text = "Donor source",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                donorTypes.forEach { type ->
                    FilterChip(
                        selected = donorType == type,
                        onClick = { donorType = type },
                        label = { Text(type.label) }
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it; errorText = null },
                label = { Text("Notes (packaging, freshness, allergens)") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("listing_description_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val servings = servingsText.toIntOrNull()
                        when {
                            title.trim().length < 2 ->
                                errorText = "Enter a food name (at least 2 characters)."
                            quantityLabel.trim().isEmpty() ->
                                errorText = "Enter a quantity (e.g., 15 boxes or 5 kg)."
                            servings == null || servings !in 1..10000 ->
                                errorText = "Enter servings between 1 and 10,000."
                            location.trim().length < 2 ->
                                errorText = "Enter a clear pickup location."
                            availabilityWindow.trim().length < 2 ->
                                errorText = "Enter the pickup availability window."
                            donorName.trim().isEmpty() ->
                                errorText = "Enter a donor or kitchen name."
                            else -> onSubmit(
                                editingListing?.id,
                                donorName.trim(),
                                donorType,
                                title.trim(),
                                description.trim(),
                                category,
                                quantityLabel.trim(),
                                servings,
                                location.trim(),
                                availabilityWindow.trim(),
                                dietaryType
                            )
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("submit_listing_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text(if (editingListing == null) "Publish listing" else "Save changes")
                    }
                }
            }
        }
    }
}
