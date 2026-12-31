package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutUser
import com.example.data.model.FoodListing
import com.example.data.model.UiState
import com.example.data.repository.FoodLoopRepository
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BrowseScreen
import com.example.ui.screens.ImpactAdminScreen
import com.example.ui.screens.PostListingSheet
import com.example.ui.screens.ProfileRegistrationSheet
import com.example.ui.screens.SdgScreen
import com.example.ui.viewmodel.AppMessage
import com.example.ui.viewmodel.FoodLoopViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class FoodLoopTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    BROWSE(R.string.nav_browse, Icons.Filled.Restaurant, Icons.Outlined.Restaurant, "nav_browse"),
    ACTIVITY(R.string.nav_activity, Icons.Filled.Inventory2, Icons.Outlined.Inventory2, "nav_activity"),
    IMPACT(R.string.nav_impact, Icons.Filled.Assessment, Icons.Outlined.Assessment, "nav_impact"),
    SDG(R.string.nav_sdg, Icons.Filled.Eco, Icons.Outlined.Eco, "nav_sdg")
}

@Composable
fun AppNavigation(auth: FirebaseAuth = Firebase.auth) {
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener drives navigation */ })
    } else {
        key(user.uid) {
            FoodLoopShell(
                currentUserId = user.uid,
                userEmail = user.email.orEmpty(),
                userDisplayName = user.displayName.orEmpty()
            )
        }
    }
}

@Composable
private fun FoodLoopShell(
    currentUserId: String,
    userEmail: String,
    userDisplayName: String
) {
    val viewModel: FoodLoopViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FoodLoopViewModel(
                    repository = FoodLoopRepository(db),
                    currentUserId = currentUserId,
                    userEmail = userEmail,
                    userDisplayName = userDisplayName
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val profileState by viewModel.userProfile.collectAsStateWithLifecycle()
    val availableListingsState by viewModel.availableListings.collectAsStateWithLifecycle()
    val myDonationsState by viewModel.myDonations.collectAsStateWithLifecycle()
    val myRequestsState by viewModel.myRequests.collectAsStateWithLifecycle()
    val adminAllListingsState by viewModel.adminAllListings.collectAsStateWithLifecycle()
    val adminAllUsersState by viewModel.adminAllUsers.collectAsStateWithLifecycle()
    val impactStats by viewModel.impactStats.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val isBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(FoodLoopTab.BROWSE) }
    var showPostSheet by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<FoodListing?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            val text = when (message) {
                is AppMessage.Success -> message.text
                is AppMessage.Error -> message.text
            }
            snackbarHostState.showSnackbar(text)
        }
    }

    val currentProfile = (profileState as? UiState.Success)?.data

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    FoodLoopTab.entries.forEach { tab ->
                        val selected = currentTab == tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentTab = tab },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag(tab.testTag)
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                floatingActionButton = {
                    if (currentTab == FoodLoopTab.BROWSE || currentTab == FoodLoopTab.ACTIVITY) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingListing = null
                                showPostSheet = true
                            },
                            icon = {
                                Icon(
                                    Icons.Outlined.Add,
                                    contentDescription = stringResource(R.string.cd_add_listing)
                                )
                            },
                            text = { Text("Share Food") },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("add_listing_fab")
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            FoodLoopTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentTab) {
                        FoodLoopTab.BROWSE -> BrowseScreen(
                            currentUserId = currentUserId,
                            userDisplayName = userDisplayName,
                            profileState = profileState,
                            availableListingsState = availableListingsState,
                            isBusy = isBusy,
                            onOpenAddListing = {
                                editingListing = null
                                showPostSheet = true
                            },
                            onOpenProfile = { showProfileSheet = true },
                            onRequestFood = { listingId, requesterName, note, onDone ->
                                viewModel.requestFood(listingId, requesterName, note, onDone)
                            },
                            onMarkCollected = viewModel::markCollected
                        )

                        FoodLoopTab.ACTIVITY -> ActivityScreen(
                            myDonationsState = myDonationsState,
                            myRequestsState = myRequestsState,
                            isBusy = isBusy,
                            onAddListing = {
                                editingListing = null
                                showPostSheet = true
                            },
                            onEditListing = { listing ->
                                editingListing = listing
                                showPostSheet = true
                            },
                            onDeleteListing = viewModel::deleteListing,
                            onReleaseRequest = viewModel::releaseRequest,
                            onMarkCollected = viewModel::markCollected,
                            onBrowseFood = { currentTab = FoodLoopTab.BROWSE }
                        )

                        FoodLoopTab.IMPACT -> ImpactAdminScreen(
                            isAdmin = isAdmin,
                            currentUserEmail = userEmail,
                            stats = impactStats,
                            adminListingsState = adminAllListingsState,
                            adminUsersState = adminAllUsersState,
                            isBusy = isBusy,
                            onRefreshAdmin = viewModel::refreshAdminStatus,
                            onMarkCollected = viewModel::markCollected,
                            onAdminReopen = viewModel::adminReopenListing,
                            onDeleteListing = viewModel::deleteListing
                        )

                        FoodLoopTab.SDG -> SdgScreen(stats = impactStats)
                    }
                }
            }
        }
    }

    if (showPostSheet) {
        PostListingSheet(
            editingListing = editingListing,
            profile = currentProfile,
            fallbackUserName = userDisplayName,
            isBusy = isBusy,
            onDismiss = {
                showPostSheet = false
                editingListing = null
            },
            onSubmit = { editId, donorName, donorType, title, desc, cat, qty, servings, loc, avail, diet ->
                viewModel.submitFoodListing(
                    editingListingId = editId,
                    donorName = donorName,
                    donorType = donorType,
                    title = title,
                    description = desc,
                    category = cat,
                    quantityLabel = qty,
                    servings = servings,
                    location = loc,
                    availabilityWindow = avail,
                    dietaryType = diet,
                    onComplete = {
                        showPostSheet = false
                        editingListing = null
                    }
                )
            }
        )
    }

    if (showProfileSheet) {
        ProfileRegistrationSheet(
            profile = currentProfile,
            userEmail = userEmail,
            fallbackName = userDisplayName,
            isAdmin = isAdmin,
            isBusy = isBusy,
            onDismiss = { showProfileSheet = false },
            onSave = { name, org, role, orgType, phone, city, address ->
                viewModel.saveProfile(
                    existing = currentProfile,
                    displayName = name,
                    organizationName = org,
                    role = role,
                    orgType = orgType,
                    phone = phone,
                    city = city,
                    address = address,
                    onComplete = { showProfileSheet = false }
                )
            },
            onSignOut = {
                showProfileSheet = false
                signOutUser(credentialManager, scope)
            }
        )
    }
}
